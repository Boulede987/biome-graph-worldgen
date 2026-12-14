package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.ONE_REGION_PER_BIOME;
import static biomegraph.builder.BuilderFixtures.TRIO;
import static biomegraph.builder.BuilderFixtures.TRIO_RADIUS;
import static biomegraph.builder.BuilderFixtures.WITH_COPIES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.tier1.HexGraph;

class WorldBuilderTest {

    private static final int RADIUS = 5;
    private static final BuildSettings NO_REPAIR = new BuildSettings(0, 0, 0, ClearingSettings.NONE);
    private static final int SEEDS_TRIED = 10;
    private static final long ANY_SEED = 1;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void aSolvableGraphGivesAWorldTheValidatorAccepts(long seed) {
        HexGraph graph = HexGraph.of(CHAIN);

        BuildResult result = new WorldBuilder().build(graph, HexLattice.of(RADIUS), seed, ONE_REGION_PER_BIOME);

        Built built = assertInstanceOf(Built.class, result, result::toString);
        assertEquals(List.of(), LayoutValidator.violations(graph, built.layout()));
    }

    @Test
    void aGraphThatNeedsCopiesBuildsAWorldTheValidatorAccepts() {
        HexGraph graph = HexGraph.of(TRIO);

        Map<Long, BuildResult> results = buildSeeds(graph, WITH_COPIES);

        assertTrue(results.values().stream().anyMatch(Built.class::isInstance), "no seed of " + SEEDS_TRIED + " built");
        results.forEach((seed, result) -> assertBuiltWorldValid(graph, seed, result));
    }

    @Test
    void aGraphThatNeedsCopiesBuildsNothingWithOneRegionPerBiome() {
        Map<Long, BuildResult> results = buildSeeds(HexGraph.of(TRIO), ONE_REGION_PER_BIOME);

        results.forEach((seed, result) -> assertInstanceOf(Failed.class, result, "seed " + seed));
    }

    @Test
    void noStepsLeavesTheWorldUnfinished() {
        BuildResult result = new WorldBuilder().build(HexGraph.of(CHAIN), HexLattice.of(RADIUS), ANY_SEED, NO_REPAIR);

        Failed failed = assertInstanceOf(Failed.class, result);
        assertFalse(failed.holes().isEmpty());
        assertEquals(failed.holes().stream().mapToInt(Hole::size).sum(), failed.unclaimedCells());
    }

    private static Map<Long, BuildResult> buildSeeds(HexGraph graph, BuildSettings settings) {
        Map<Long, BuildResult> results = new TreeMap<>();
        for (long seed = 0; seed < SEEDS_TRIED; seed++) {
            results.put(seed, new WorldBuilder().build(graph, HexLattice.of(TRIO_RADIUS), seed, settings));
        }
        return results;
    }

    private static void assertBuiltWorldValid(HexGraph graph, long seed, BuildResult result) {
        if (!(result instanceof Built built)) {
            return;
        }
        assertEquals(List.of(), LayoutValidator.violations(graph, built.layout()), "seed " + seed);
        assertTrue(built.stats().regionCount() > graph.biomes().size(), "seed " + seed + " built without copies");
    }
}
