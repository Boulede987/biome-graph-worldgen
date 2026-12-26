package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexBlockMapping;

class CellRasterizerTest {

    private static final int RADIUS = 4;
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final long SEED = 11;
    private static final double STRONG = 30;
    private static final int SAMPLE_STEP_BLOCKS = 13;
    private static final JitteredHexes PLAIN = JitteredHexes.draw(SEED, new JitterSettings(1, 0, 0, 0), MAPPING);
    private static final JitteredHexes JITTERED = JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING);
    /** Grid ties on a hex side may land either way; a block off the side, they may not. */
    private static final int[][] TIE_STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    @Test
    void anUnshapedRasterReadsTheHexOfEachQuartCentre() {
        CellRaster raster = CellRasterizer.render(MAPPING, BorderWarp.of(SEED, 0, WarpSettings.WORLD), PLAIN, 1);
        int reachX = (int) MAPPING.extentXBlocks();
        int reachZ = (int) MAPPING.extentZBlocks();
        for (int blockX = -reachX; blockX <= reachX; blockX += SAMPLE_STEP_BLOCKS) {
            for (int blockZ = -reachZ; blockZ <= reachZ; blockZ += SAMPLE_STEP_BLOCKS) {
                assertReadsQuartCentre(raster, blockX, blockZ);
            }
        }
    }

    @Test
    void threadCountDoesNotChangeTheRaster() {
        BorderWarp warp = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);

        assertEquals(CellRasterizer.render(MAPPING, warp, JITTERED, 1).fingerprint(), CellRasterizer.render(MAPPING, warp, JITTERED, 3).fingerprint());
    }

    @Test
    void aBendChangesTheRaster() {
        assertNotEquals(CellRasterizer.render(MAPPING, BorderWarp.of(SEED, 0, WarpSettings.WORLD), PLAIN, 2).fingerprint(),
            CellRasterizer.render(MAPPING, BorderWarp.of(SEED, STRONG, WarpSettings.WORLD), PLAIN, 2).fingerprint());
    }

    @Test
    void jitterChangesTheRaster() {
        BorderWarp unbent = BorderWarp.of(SEED, 0, WarpSettings.WORLD);

        assertNotEquals(CellRasterizer.render(MAPPING, unbent, PLAIN, 2).fingerprint(), CellRasterizer.render(MAPPING, unbent, JITTERED, 2).fingerprint());
    }

    /** No quart just beyond the raster bends onto a jittered map hex: every such point is sampled. */
    @Test
    void justBeyondTheRasterNothingBendsOntoTheMap() {
        BorderWarp warp = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);
        CellRaster raster = CellRasterizer.render(MAPPING, warp, JITTERED, 2);
        int west = raster.minQuartX() - 1;
        int east = raster.minQuartX() + raster.widthQuarts();
        int north = raster.minQuartZ() - 1;
        int south = raster.minQuartZ() + raster.depthQuarts();
        for (int quartX = west; quartX <= east; quartX++) {
            assertBendsBeyondTheMap(warp, quartX, north);
            assertBendsBeyondTheMap(warp, quartX, south);
        }
        for (int quartZ = north; quartZ <= south; quartZ++) {
            assertBendsBeyondTheMap(warp, west, quartZ);
            assertBendsBeyondTheMap(warp, east, quartZ);
        }
    }

    private static void assertBendsBeyondTheMap(BorderWarp warp, int quartX, int quartZ) {
        BentPoint bent = warp.bentPoint(CellRaster.quartCentre(quartX), CellRaster.quartCentre(quartZ));
        int sample = JITTERED.sampleAt(bent.blockX(), bent.blockZ());

        assertTrue(sample == JitteredHexes.NOT_DRAWN || !JITTERED.isInsideMap(sample), "quart " + quartX + ", " + quartZ + " bends to " + bent);
    }

    private static void assertReadsQuartCentre(CellRaster raster, int blockX, int blockZ) {
        int centreX = CellRaster.quartCentre(CellRaster.quartOf(blockX));
        int centreZ = CellRaster.quartCentre(CellRaster.quartOf(blockZ));

        int read = raster.cellAt(blockX, blockZ);
        boolean tie = false;
        for (int[] step : TIE_STEPS) {
            tie |= MAPPING.cellAt(centreX + step[0], centreZ + step[1]) == read;
        }

        assertTrue(MAPPING.cellAt(centreX, centreZ) == read || tie, "block " + blockX + ", " + blockZ + " read " + read);
    }
}
