package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.layout.WorldLayout;

class WorldMapTest {

    private static final BiomeId SEA = new BiomeId("test", "sea");
    private static final BiomeId LAND = new BiomeId("test", "land");
    private static final BiomeId HILLS = new BiomeId("test", "hills");
    /** Radius 1: the centre hex and its six neighbours. */
    private static final WorldLayout LAYOUT = new WorldLayout(1, List.of(LAND, SEA, HILLS, SEA, SEA, LAND, SEA));
    private static final int MIN_QUART_X = -1;
    private static final int MIN_QUART_Z = 0;
    private static final int WIDTH_QUARTS = 3;
    private static final int DEPTH_QUARTS = 2;
    /** Row by row from the north-west quart. */
    private static final int[] CELLS = {1, 0, 2, 3, 4, 5};
    private static final boolean[] INSIDE = {false, true, false, false, true, false};
    private static final CellRaster RASTER = CellRaster.of(MIN_QUART_X, MIN_QUART_Z, WIDTH_QUARTS, DEPTH_QUARTS, CELLS, INSIDE);
    private static final ReliefId PLAINS = new ReliefId("test", "relief/plains");
    private static final ReliefId FLAT = new ReliefId("test", "relief/flat");
    private static final List<ReliefId> RELIEFS = List.of(PLAINS, FLAT, FLAT, FLAT, FLAT, PLAINS, FLAT);
    private static final WorldMap MAP = new WorldMap(LAYOUT, RASTER, RELIEFS, 0);

    @Test
    void insideTheRasterEachBlockReadsItsQuart() {
        assertEquals(0, MAP.cellAtBlock(1, 3));
        assertEquals(4, MAP.cellAtBlock(0, 7));
        assertEquals(HILLS, MAP.biomeAtBlock(4, 0));
    }

    @Test
    void beyondTheRasterEachBlockReadsTheNearestEdgeQuart() {
        assertEquals(1, MAP.cellAtBlock(-500, 1), "west of the north-west quart");
        assertEquals(2, MAP.cellAtBlock(900, -900), "north-east beyond the corner");
        assertEquals(4, MAP.cellAtBlock(2, 600), "south of the middle column");
        assertEquals(5, MAP.cellAtBlock(700, 5), "east of the south-east quart");
    }

    @Test
    void eachBlockReadsTheReliefOfItsHexAndBeyondTheRasterOfTheNearestEdgeQuart() {
        assertEquals(PLAINS, MAP.reliefAtBlock(1, 3), "quart reading hex 0");
        assertEquals(PLAINS, MAP.reliefAtBlock(700, 5), "beyond the south-east quart, hex 5");
        assertEquals(FLAT, MAP.reliefOfQuart(-9, 0), "clamped to the north-west quart, hex 1");
    }

    @Test
    void theReliefsAreListedOnceInNameOrder() {
        assertEquals(List.of(FLAT, PLAINS), MAP.reliefs());
    }

    @Test
    void aReliefCountOtherThanTheHexCountIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new WorldMap(LAYOUT, RASTER, List.of(FLAT), 0));

        assertTrue(error.getMessage().contains("1 reliefs for the layout's 7 hexes"), error.getMessage());
    }

    @Test
    void theBiomesAreListedOnceInNameOrder() {
        assertEquals(List.of(HILLS, LAND, SEA), MAP.biomes());
    }

    @Test
    void aSpawnHexOutsideTheLayoutIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new WorldMap(LAYOUT, RASTER, RELIEFS, 7));

        assertTrue(error.getMessage().contains("spawn hex 7"), error.getMessage());
    }

    @Test
    void aRasterWithoutQuartsOrWithTooFewSamplesIsRejected() {
        IllegalArgumentException empty = assertThrows(IllegalArgumentException.class, () -> CellRaster.of(0, 0, 0, 2, new int[0], new boolean[0]));
        IllegalArgumentException negative = assertThrows(IllegalArgumentException.class, () -> CellRaster.of(0, 0, -2, -3, new int[6], new boolean[6]));
        IllegalArgumentException overflowing = assertThrows(IllegalArgumentException.class,
            () -> CellRaster.of(0, 0, 1 << 16, 1 << 16, new int[0], new boolean[0]));

        assertTrue(empty.getMessage().contains("0 x 2"), empty.getMessage());
        assertTrue(negative.getMessage().contains("-2 x -3"), negative.getMessage());
        assertTrue(overflowing.getMessage().contains("65536 x 65536"), overflowing.getMessage());
    }

    @Test
    void aRasterReadingAHexOutsideTheLayoutIsRejected() {
        int[] cells = CELLS.clone();
        cells[3] = 9;
        CellRaster raster = CellRaster.of(MIN_QUART_X, MIN_QUART_Z, WIDTH_QUARTS, DEPTH_QUARTS, cells, INSIDE);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new WorldMap(LAYOUT, raster, RELIEFS, 0));

        assertTrue(error.getMessage().contains("sample 3 reads hex 9"), error.getMessage());
    }
}
