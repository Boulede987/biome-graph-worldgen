package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class SizeTargetsTest {

    @Test
    void targetsStayInRangeAndFillTheMap() {
        HexGraph graph = HexGraph.of(SeedPlacementTest.CHAIN);
        int cells = HexLattice.of(5).cellCount();

        int[] targets = SizeTargets.of(graph, cells);

        assertEquals(cells, Arrays.stream(targets).sum());
        for (int biome = 0; biome < targets.length; biome++) {
            HexCountRange range = graph.hexCount(graph.biomes().get(biome).id());
            assertTrue(targets[biome] >= Math.max(1, range.min()) && targets[biome] <= range.max(), "biome " + biome + " target " + targets[biome]);
        }
    }

    @Test
    void aMapLargerThanEveryMaximumGetsEveryMaximum() {
        HexGraph graph = HexGraph.of(SeedPlacementTest.CHAIN);

        int[] targets = SizeTargets.of(graph, 10_000);

        for (int biome = 0; biome < targets.length; biome++) {
            assertEquals(graph.hexCount(graph.biomes().get(biome).id()).max(), targets[biome]);
        }
    }
}
