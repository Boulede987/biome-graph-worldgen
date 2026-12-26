package biomegraph.warp;

import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.layout.WorldLayout;

/**
 * A player world's final biome map, as its chunks read it: the layout, its shaped raster, each hex's
 * relief, and the spawn hex chosen when the player world was created. Made once and stored with the player world, so
 * neither the graph nor the mod's code can change it later. Beyond the raster each block reads the
 * raster's nearest edge quart: open border ocean, recomputed from nothing.
 */
public final class WorldMap {

    private final WorldLayout layout;
    private final CellRaster raster;
    private final List<ReliefId> reliefByCell;
    private final int spawnCell;

    public WorldMap(WorldLayout layout, CellRaster raster, List<ReliefId> reliefByCell, int spawnCell) {
        int cellCount = layout.biomeByCell().size();
        if (reliefByCell.size() != cellCount) {
            throw new IllegalArgumentException(reliefByCell.size() + " reliefs for the layout's " + cellCount + " hexes");
        }
        if (spawnCell < 0 || spawnCell >= cellCount) {
            throw new IllegalArgumentException("spawn hex " + spawnCell + " is not one of the layout's " + cellCount + " hexes");
        }
        requireLayoutCells(raster, cellCount);
        this.layout = layout;
        this.raster = raster;
        this.reliefByCell = List.copyOf(reliefByCell);
        this.spawnCell = spawnCell;
    }

    public int cellAtBlock(int blockX, int blockZ) {
        int column = Math.clamp(CellRaster.quartOf(blockX) - raster.minQuartX(), 0, raster.widthQuarts() - 1);
        int row = Math.clamp(CellRaster.quartOf(blockZ) - raster.minQuartZ(), 0, raster.depthQuarts() - 1);
        return raster.cellOfQuart(column, row);
    }

    public BiomeId biomeAtBlock(int blockX, int blockZ) {
        return layout.biomeByCell().get(cellAtBlock(blockX, blockZ));
    }

    public ReliefId reliefAtBlock(int blockX, int blockZ) {
        return reliefByCell.get(cellAtBlock(blockX, blockZ));
    }

    /** The relief of the quart {@code column} quarts east and {@code row} south of the raster's north-west corner, clamped to the raster. */
    public ReliefId reliefOfQuart(int column, int row) {
        return reliefByCell.get(raster.cellOfQuart(Math.clamp(column, 0, raster.widthQuarts() - 1), Math.clamp(row, 0, raster.depthQuarts() - 1)));
    }

    /** Every relief the map uses, in name order. */
    public List<ReliefId> reliefs() {
        return reliefByCell.stream().distinct().sorted().toList();
    }

    public List<ReliefId> reliefByCell() {
        return reliefByCell;
    }

    /** Every biome the map uses, in name order: an order no graph edit can change. */
    public List<BiomeId> biomes() {
        return layout.biomeByCell().stream().distinct().sorted().toList();
    }

    public WorldLayout layout() {
        return layout;
    }

    public CellRaster raster() {
        return raster;
    }

    public int spawnCell() {
        return spawnCell;
    }

    private static void requireLayoutCells(CellRaster raster, int cellCount) {
        for (int sample = 0; sample < raster.sampleCount(); sample++) {
            requireLayoutCell(raster, sample, cellCount);
        }
    }

    private static void requireLayoutCell(CellRaster raster, int sample, int cellCount) {
        int cell = raster.cellOfSample(sample);
        if (cell < 0 || cell >= cellCount) {
            throw new IllegalArgumentException("raster sample " + sample + " reads hex " + cell + ", not one of the layout's " + cellCount + " hexes");
        }
    }
}
