package biomegraph.terrain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;

class PlaceholderBlocksTest {

    /** Hash of every placeholder block id in order. */
    private static final String PINNED_BLOCK_ORDER = "909265472";

    @Test
    void everyBiomeGetsItsOwnBlock() {
        List<BiomeId> biomes = biomesOf(PlaceholderBlocks.ALL.size());

        Map<BiomeId, String> blocks = PlaceholderBlocks.of(biomes);

        assertEquals(biomes.size(), blocks.size());
        assertEquals(blocks.size(), new HashSet<>(blocks.values()).size());
    }

    @Test
    void blocksFollowTheOrderGiven() {
        List<BiomeId> biomes = biomesOf(2);

        Map<BiomeId, String> blocks = PlaceholderBlocks.of(biomes);

        assertEquals(PlaceholderBlocks.ALL.get(0), blocks.get(biomes.get(0)));
        assertEquals(PlaceholderBlocks.ALL.get(1), blocks.get(biomes.get(1)));
    }

    @Test
    void moreBiomesThanBlocksIsRejected() {
        List<BiomeId> biomes = biomesOf(PlaceholderBlocks.ALL.size() + 1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> PlaceholderBlocks.of(biomes));

        assertTrue(error.getMessage().contains(PlaceholderBlocks.ALL.size() + " distinct blocks"), error.getMessage());
    }

    @Test
    void aBiomeListedTwiceIsRejected() {
        BiomeId twice = new BiomeId("test", "twice");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> PlaceholderBlocks.of(List.of(twice, twice)));

        assertTrue(error.getMessage().startsWith(twice + " is listed twice"), error.getMessage());
    }

    /** Chunks already made keep their blocks; a new order would recolour only new chunks. Change it only with a new world map format version. */
    @Test
    void theBlockOrderIsPinned() {
        assertEquals(PINNED_BLOCK_ORDER, String.valueOf(String.join(",", PlaceholderBlocks.ALL).hashCode()),
            "the placeholder block order changed: bump WorldMapFile.FORMAT_VERSION and update this pin");
    }

    private static List<BiomeId> biomesOf(int biomeCount) {
        return IntStream.range(0, biomeCount).mapToObj(index -> new BiomeId("test", "biome" + index)).toList();
    }
}
