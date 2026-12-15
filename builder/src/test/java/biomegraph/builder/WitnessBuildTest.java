package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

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
    private static final int BUILD_SEEDS = 5;
    private static final BuildSettings SETTINGS = BuilderFixtures.SMALL_MAP;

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
