package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Graphs derived from a random world have a valid world by construction, so a seed that never builds is the builder's fault. */
class WitnessBuildTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long HOLED_GRAPH_SEED = 4;
    private static final int BUILD_SEEDS = 5;
    private static final BuildSettings SETTINGS = new BuildSettings(10_000, 200_000, RegionPlan.DEFAULT_COPY_FILL);

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void someSeedBuildsAWorldForAnExactWitnessGraph(long graphSeed) {
        WorldLayout witness = RandomLayouts.grow(RADIUS, BIOMES, graphSeed);

        assertSomeSeedBuilds(WitnessGraphs.exact(witness));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void someSeedBuildsAWorldForALooseWitnessGraph(long graphSeed) {
        WorldLayout witness = RandomLayouts.grow(RADIUS, BIOMES, graphSeed);

        assertSomeSeedBuilds(WitnessGraphs.loose(witness, graphSeed));
    }

    /** Repair and filling alone leave holes on this graph and seed; clearing rounds close them. */
    @Test
    void clearingBuildsAWorldThatRepairAndFillingAloneDoNot() {
        HexGraph graph = HexGraph.of(WitnessGraphs.loose(RandomLayouts.grow(RADIUS, BIOMES, HOLED_GRAPH_SEED), HOLED_GRAPH_SEED));
        BuildSettings withoutClearing = new BuildSettings(SETTINGS.placementSteps(), SETTINGS.repairSteps(), SETTINGS.copyFill(), ClearingSettings.NONE);

        BuildResult without = new WorldBuilder().build(graph, HexLattice.of(RADIUS), 0, withoutClearing);
        BuildResult with = new WorldBuilder().build(graph, HexLattice.of(RADIUS), 0, SETTINGS);

        assertTrue(without instanceof Failed failed && failed.unclaimedCells() > 0, "no hole left to clear: " + without.stats());
        assertInstanceOf(Built.class, with);
    }

    /** WorldBuilder runs the validator itself: Built means the layout passed it. */
    private static void assertSomeSeedBuilds(BiomeGraph graph) {
        List<BuildResult> results = new ArrayList<>();
        for (long seed = 0; seed < BUILD_SEEDS; seed++) {
            BuildResult result = new WorldBuilder().build(HexGraph.of(graph), HexLattice.of(RADIUS), seed, SETTINGS);
            if (result instanceof Built) {
                return;
            }
            results.add(result);
        }
        fail("no seed of " + BUILD_SEEDS + " built: " + results.stream().map(BuildResult::stats).toList());
    }
}
