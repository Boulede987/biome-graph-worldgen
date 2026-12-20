package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.NO_WORLD;
import static biomegraph.builder.BuilderFixtures.NO_WORLD_RADIUS;
import static biomegraph.builder.BuilderFixtures.RULE_MIX;
import static biomegraph.builder.BuilderFixtures.SMALL_MAP;
import static biomegraph.builder.BuilderFixtures.TRIO;
import static biomegraph.builder.BuilderFixtures.TRIO_RADIUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.RuleKind;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class WorldBuilderTest {

    private static final int RADIUS = 5;
    private static final int WITNESS_RADIUS = 8;
    private static final int WITNESS_BIOMES = 8;
    private static final int REPAIR_SEEDS = 5;
    private static final long ANY_SEED = 1;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void aSolvableGraphGivesAWorldTheValidatorAccepts(long seed) {
        HexGraph graph = HexGraph.of(CHAIN);

        BuildResult result = new WorldBuilder().build(graph, HexLattice.of(RADIUS), seed, SMALL_MAP);

        Built built = assertInstanceOf(Built.class, result, result::toString);
        assertEquals(List.of(), LayoutValidator.violations(graph, built.layout()));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void everyKindOfRuleIsMet(long seed) {
        BuildResult result = new WorldBuilder().build(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), seed, SMALL_MAP);

        assertInstanceOf(Built.class, result, result::toString);
    }

    @Test
    void aGraphThatNeedsCopiesBuildsThem() {
        BuildResult result = new WorldBuilder().build(HexGraph.of(TRIO), HexLattice.of(TRIO_RADIUS), ANY_SEED, SMALL_MAP);

        Built built = assertInstanceOf(Built.class, result, result::toString);
        assertTrue(built.stats().regionCount() > TRIO.biomes().size(), built.stats().toString());
    }

    @Test
    void aGraphWithNoWorldFailsNamingSizeOrContactRules() {
        BuildResult result = new WorldBuilder().build(HexGraph.of(NO_WORLD), HexLattice.of(NO_WORLD_RADIUS), ANY_SEED, SMALL_MAP);

        Failed failed = assertInstanceOf(Failed.class, result);
        assertTrue(failed.violations().stream().map(LayoutViolation::rule).anyMatch(rule -> rule == RuleKind.SIZE || rule == RuleKind.ADJACENCY),
            failed.violations().toString());
    }

    @Test
    void aGraphWithNoWorldEndsAboveZeroCost() {
        BuildResult result = new WorldBuilder().build(HexGraph.of(NO_WORLD), HexLattice.of(NO_WORLD_RADIUS), ANY_SEED, SMALL_MAP);

        assertTrue(result.stats().finalCost() > 0, result.stats().toString());
    }

    @Test
    void theSameSeedBuildsTheSameWorld() {
        HexGraph graph = HexGraph.of(RULE_MIX);

        Built first = assertInstanceOf(Built.class, new WorldBuilder().build(graph, HexLattice.of(RADIUS), ANY_SEED, SMALL_MAP));
        Built second = assertInstanceOf(Built.class, new WorldBuilder().build(graph, HexLattice.of(RADIUS), ANY_SEED, SMALL_MAP));

        assertEquals(LayoutHash.of(first.layout()), LayoutHash.of(second.layout()));
    }

    @Test
    void aValidWorldNeedsNoRepair() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, ANY_SEED);

        BuildResult result = new WorldBuilder().repair(HexGraph.of(WitnessGraphs.exact(world)), world, ANY_SEED, BuildSettings.EDIT_REPAIR);

        Built built = assertInstanceOf(Built.class, result);
        assertEquals(world, built.layout());
        assertEquals(0, built.stats().movesMade());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void aWorldIsRepairedAfterAPairItUsesIsForbidden(long graphSeed) {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, graphSeed);
        BiomeGraph loose = WitnessGraphs.loose(world, graphSeed);
        HexGraph edited = HexGraph.of(GraphEdits.apply(loose, world, GraphEdits.Kind.FORBID_USED_PAIR, graphSeed));
        assertFalse(LayoutValidator.violations(edited, world).isEmpty(), "the edit left the world valid, so there is nothing to repair");

        WorldLayout repaired = firstRepair(edited, world, graphSeed);

        assertEquals(List.of(), LayoutValidator.violations(edited, repaired));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void aWorldIsRepairedAfterABiomeItUsesIsDeleted(long seed) {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, seed);
        BiomeGraph loose = WitnessGraphs.loose(world, seed);
        HexGraph edited = HexGraph.of(GraphEdits.apply(loose, world, GraphEdits.Kind.REMOVE_BIOME, seed));
        assertEquals(List.of(RuleKind.DELETED_BIOME), LayoutValidator.violations(edited, world).stream().map(LayoutViolation::rule).toList());

        WorldLayout repaired = firstRepair(edited, world, seed);

        assertEquals(List.of(), LayoutValidator.violations(edited, repaired));
    }

    @Test
    void aRepairUnderAGraphWithNoWorldFailsWithBrokenRules() {
        HexGraph graph = HexGraph.of(NO_WORLD);
        WorldLayout allSea = new WorldLayout(NO_WORLD_RADIUS, Collections.nCopies(HexLattice.of(NO_WORLD_RADIUS).cellCount(), TinyGraphs.SEA));

        BuildResult result = new WorldBuilder().repair(graph, allSea, ANY_SEED, SMALL_MAP);

        Failed failed = assertInstanceOf(Failed.class, result);
        assertTrue(failed.stats().finalCost() > 0, failed.stats().toString());
    }

    private static WorldLayout firstRepair(HexGraph edited, WorldLayout world, long graphSeed) {
        for (long seed = 0; seed < REPAIR_SEEDS; seed++) {
            if (new WorldBuilder().repair(edited, world, seed, SMALL_MAP) instanceof Built built) {
                return built.layout();
            }
        }
        throw new AssertionError("graph seed " + graphSeed + ": none of " + REPAIR_SEEDS + " repair seeds repaired the world");
    }
}
