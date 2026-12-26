package biomegraph.warp;

import java.util.function.IntPredicate;

import biomegraph.hex.HexBlockMapping;

/** An unbent raster's samples, to edit into the damage a bad bend would do before checking them. */
final class EditableRaster {

    private static final int MARGIN_QUARTS = 4;

    private final int minQuartX;
    private final int minQuartZ;
    private final int widthQuarts;
    private final int depthQuarts;
    private final int[] cells;
    private final boolean[] insideMap;

    private EditableRaster(HexBlockMapping mapping) {
        this.minQuartX = CellRaster.quartOf((int) -Math.ceil(mapping.extentXBlocks())) - MARGIN_QUARTS;
        this.minQuartZ = CellRaster.quartOf((int) -Math.ceil(mapping.extentZBlocks())) - MARGIN_QUARTS;
        this.widthQuarts = 2 * -minQuartX + 1;
        this.depthQuarts = 2 * -minQuartZ + 1;
        this.cells = new int[widthQuarts * depthQuarts];
        this.insideMap = new boolean[cells.length];
        for (int sample = 0; sample < cells.length; sample++) {
            cells[sample] = mapping.cellAt(blockX(sample), blockZ(sample));
            insideMap[sample] = mapping.isInsideMap(blockX(sample), blockZ(sample));
        }
    }

    static EditableRaster unbent(HexBlockMapping mapping) {
        return new EditableRaster(mapping);
    }

    /** Samples reading {@code fromCell} whose centre passes the test now read {@code toCell}, inside the map. */
    EditableRaster replace(int fromCell, BlockTest where, int toCell) {
        for (int sample = 0; sample < cells.length; sample++) {
            replaceSample(sample, fromCell, where, toCell);
        }
        return this;
    }

    EditableRaster replace(int fromCell, int toCell) {
        return replace(fromCell, (blockX, blockZ) -> true, toCell);
    }

    /** Samples whose centre passes the test read {@code toCell}, inside the map, whatever they read before. */
    EditableRaster paint(BlockTest where, int toCell) {
        IntPredicate any = cell -> true;
        for (int sample = 0; sample < cells.length; sample++) {
            paintSample(sample, any, where, toCell);
        }
        return this;
    }

    /** Samples whose centre passes the test read {@code toCell} as border beyond the map. */
    EditableRaster paintBeyond(BlockTest where, int toCell) {
        for (int sample = 0; sample < cells.length; sample++) {
            paintBeyondSample(sample, where, toCell);
        }
        return this;
    }

    CellRaster build() {
        return new CellRaster(minQuartX, minQuartZ, widthQuarts, depthQuarts, cells.clone(), insideMap.clone());
    }

    private void paintBeyondSample(int sample, BlockTest where, int toCell) {
        if (where.test(blockX(sample), blockZ(sample))) {
            cells[sample] = toCell;
            insideMap[sample] = false;
        }
    }

    private void replaceSample(int sample, int fromCell, BlockTest where, int toCell) {
        paintSample(sample, cell -> cell == fromCell, where, toCell);
    }

    private void paintSample(int sample, IntPredicate fromCell, BlockTest where, int toCell) {
        if (fromCell.test(cells[sample]) && where.test(blockX(sample), blockZ(sample))) {
            cells[sample] = toCell;
            insideMap[sample] = true;
        }
    }

    private int blockX(int sample) {
        return CellRaster.quartCentre(minQuartX + sample % widthQuarts);
    }

    private int blockZ(int sample) {
        return CellRaster.quartCentre(minQuartZ + sample / widthQuarts);
    }

    @FunctionalInterface
    interface BlockTest {
        boolean test(int blockX, int blockZ);
    }
}
