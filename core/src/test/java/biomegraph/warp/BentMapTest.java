package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexBlockMapping;

class BentMapTest {

    private static final int RADIUS = 3;
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final long SEED = 21;
    private static final double STRONG = 30;
    private static final BorderWarp WARP = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);
    private static final CellRaster RASTER = CellRasterizer.render(MAPPING, WARP, JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING), 2);
    private static final BentMap MAP = new BentMap(RASTER, WARP, MAPPING);

    @Test
    void insideTheRasterTheMapReadsTheRaster() {
        assertEquals(RASTER.cellAt(130, -40), MAP.cellAtBlock(130, -40));
    }

    /** The raster's edge reads the rim hex at each bent point; past the edge the map reads the same, so no seam shows. */
    @Test
    void pastTheRastersEdgeTheBorderContinuesAsAtTheEdge() {
        int lastColumn = RASTER.widthQuarts() - 1;
        for (int row = 0; row < RASTER.depthQuarts(); row++) {
            int blockZ = CellRaster.quartCentre(RASTER.minQuartZ() + row);
            assertEquals(rimAtBentQuart(CellRaster.quartCentre(RASTER.minQuartX() + lastColumn), blockZ), RASTER.cellOfQuart(lastColumn, row), "row " + row);
            int beyondX = CellRaster.quartCentre(RASTER.minQuartX() + RASTER.widthQuarts());
            assertEquals(rimAtBentQuart(beyondX, blockZ), MAP.cellAtBlock(beyondX, blockZ), "row " + row);
        }
    }

    private static int rimAtBentQuart(int blockX, int blockZ) {
        BentPoint bent = WARP.bentPoint(blockX, blockZ);
        return MAPPING.rimCellAt(bent.blockX(), bent.blockZ());
    }
}
