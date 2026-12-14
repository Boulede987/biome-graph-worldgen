package biomegraph.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.tier1.HexGraph;

class WitnessGraphsTest {

    private static final int RADIUS = 10;
    private static final int BIOMES = 12;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void theWorldSatisfiesTheExactGraphDerivedFromIt(long seed) {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, seed);

        BiomeGraph graph = WitnessGraphs.exact(world);

        assertEquals(BIOMES, graph.biomes().size());
        assertEquals(List.of(), LayoutValidator.violations(HexGraph.of(graph), world));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void theWorldSatisfiesTheLooseGraphDerivedFromIt(long seed) {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, seed);

        BiomeGraph graph = WitnessGraphs.loose(world, seed);

        assertEquals(List.of(), LayoutValidator.violations(HexGraph.of(graph), world));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void theLooseGraphAllowsEverythingTheExactOneDoes(long seed) {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, seed);

        BiomeGraph exact = WitnessGraphs.exact(world);
        BiomeGraph loose = WitnessGraphs.loose(world, seed);

        assertTrue(loose.allowedPairs().containsAll(exact.allowedPairs()));
        assertTrue(loose.borderNeighbours().containsAll(exact.borderNeighbours()));
    }
}
