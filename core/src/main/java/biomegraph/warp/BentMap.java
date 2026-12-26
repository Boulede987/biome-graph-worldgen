package biomegraph.warp;

import biomegraph.hex.HexBlockMapping;

/**
 * The world's shaped biome map: the cell each block reads. Inside the raster the shaped cell; beyond
 * it, where only the endless border lies, the rim hex toward the block's bent point, as the raster's
 * edge reads it, so no seam shows where the raster ends.
 */
public final class BentMap {

    private final CellRaster raster;
    private final BorderWarp warp;
    private final HexBlockMapping mapping;

    BentMap(CellRaster raster, BorderWarp warp, HexBlockMapping mapping) {
        this.raster = raster;
        this.warp = warp;
        this.mapping = mapping;
    }

    public int cellAtBlock(int blockX, int blockZ) {
        if (raster.covers(blockX, blockZ)) {
            return raster.cellAt(blockX, blockZ);
        }
        BentPoint bent = warp.bentPoint(CellRaster.quartCentre(CellRaster.quartOf(blockX)), CellRaster.quartCentre(CellRaster.quartOf(blockZ)));
        return mapping.rimCellAt(bent.blockX(), bent.blockZ());
    }

    public CellRaster raster() {
        return raster;
    }
}
