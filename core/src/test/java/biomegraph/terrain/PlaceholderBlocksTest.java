package biomegraph.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;

class PlaceholderBlocksTest {

    private static final int ONE_HEX_BLOCKS = 100;

    @Test
    void everyBiomeGetsItsOwnBlock() {
        BiomeGraph graph = graphOf(PlaceholderBlocks.ALL.size());

        Map<BiomeId, String> blocks = PlaceholderBlocks.of(graph);

        assertEquals(graph.biomes().size(), blocks.size());
        assertEquals(blocks.size(), new HashSet<>(blocks.values()).size());
    }

    @Test
    void blocksFollowGraphOrder() {
        BiomeGraph graph = graphOf(2);

        Map<BiomeId, String> blocks = PlaceholderBlocks.of(graph);

        assertEquals(PlaceholderBlocks.ALL.get(0), blocks.get(graph.biomes().get(0).id()));
        assertEquals(PlaceholderBlocks.ALL.get(1), blocks.get(graph.biomes().get(1).id()));
    }

    @Test
    void moreBiomesThanBlocksIsRejected() {
        BiomeGraph graph = graphOf(PlaceholderBlocks.ALL.size() + 1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> PlaceholderBlocks.of(graph));

        assertTrue(error.getMessage().contains(PlaceholderBlocks.ALL.size() + " distinct blocks"), error.getMessage());
    }

    /** Biomes test:biome0 .. test:biome(n-1), the first touching the border. */
    private static BiomeGraph graphOf(int biomeCount) {
        TinyGraphs graph = new TinyGraphs();
        for (int index = 0; index < biomeCount; index++) {
            graph.biome(new BiomeId("test", "biome" + index), ONE_HEX_BLOCKS, ONE_HEX_BLOCKS);
        }
        return graph.border(new BiomeId("test", "biome0")).graph();
    }
}
