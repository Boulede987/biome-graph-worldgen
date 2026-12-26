package biomegraph.warp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import biomegraph.hex.HexBlockMapping;

/**
 * The jittered hex outlines drawn once on a fine grid, so each bent point looks its cell up instead of
 * testing polygons. A sample takes the outline containing its centre (scanline, even-odd); shared
 * sides are the same points in both outlines and crossings are computed from the lower end, so a
 * sample on a shared side falls in exactly one hex. Where moved corners and side bumps make two
 * neighbouring outlines overlap by a few samples, the hex drawn last takes them; the check judges the
 * map that results. A sample no outline takes and that the space beyond the ring cannot reach is a gap
 * where outlines cross: between border hexes only it is border; next to a map hex it is recorded
 * (and read as that hex) for the check to reject.
 */
final class JitteredHexes {

    /** Sample centres on even blocks, so a quart centre (4q + 2) is a sample centre. */
    static final int GRID_BLOCKS = 2;
    private static final double HALF_SAMPLE = 0.5;
    /** Not {@link HexOutline#BORDER}: a border sample is drawn. */
    private static final int UNFILLED = Integer.MIN_VALUE;
    private static final int BEYOND = Integer.MIN_VALUE + 1;
    static final int NOT_DRAWN = -1;
    /** One free sample on each side, so the space beyond the ring is connected around it. */
    private static final int FREE_FRAME = 1;
    private static final int FIRST_STACK = 1 << 16;

    private final int minColumn;
    private final int minRow;
    private final int width;
    private final int depth;
    private final int[] cells;
    private final double reachBeyondMapBlocks;
    private final List<Gap> gapsNextToMap = new ArrayList<>();

    /** A sample in no outline, at block (blockX, blockZ), next to map hex {@code cell}. */
    record Gap(int blockX, int blockZ, int cell) {
    }

    private JitteredHexes(List<HexOutline> outlines, HexBlockMapping mapping) {
        double[] bounds = bounds(outlines);
        this.minColumn = (int) Math.floor(bounds[0] / GRID_BLOCKS) - FREE_FRAME;
        this.minRow = (int) Math.floor(bounds[1] / GRID_BLOCKS) - FREE_FRAME;
        this.width = (int) Math.ceil(bounds[2] / GRID_BLOCKS) - minColumn + 1 + FREE_FRAME;
        this.depth = (int) Math.ceil(bounds[3] / GRID_BLOCKS) - minRow + 1 + FREE_FRAME;
        this.cells = new int[width * depth];
        this.reachBeyondMapBlocks = reachBeyondMap(outlines, mapping);
        Arrays.fill(cells, UNFILLED);
        for (HexOutline outline : outlines) {
            fill(outline);
        }
        markBeyond();
        closeGaps();
    }

    static JitteredHexes draw(long seed, JitterSettings settings, HexBlockMapping mapping) {
        return drawn(EdgeJitter.outlines(seed, settings, mapping), mapping);
    }

    static JitteredHexes drawn(List<HexOutline> outlines, HexBlockMapping mapping) {
        return new JitteredHexes(outlines, mapping);
    }

    /** Gaps the crossing outlines left next to map hexes, in sample order. */
    List<Gap> gapsNextToMap() {
        return List.copyOf(gapsNextToMap);
    }

    /** Index of the sample under the point, or {@link #NOT_DRAWN} beyond the ring of border hexes. */
    int sampleAt(double blockX, double blockZ) {
        int column = (int) Math.floor(blockX / GRID_BLOCKS + HALF_SAMPLE) - minColumn;
        int row = (int) Math.floor(blockZ / GRID_BLOCKS + HALF_SAMPLE) - minRow;
        if (column < 0 || row < 0 || column >= width || row >= depth) {
            return NOT_DRAWN;
        }
        int sample = row * width + column;
        return cells[sample] == BEYOND ? NOT_DRAWN : sample;
    }

    int cellOfSample(int sample) {
        return cells[sample];
    }

    boolean isInsideMap(int sample) {
        return cells[sample] != HexOutline.BORDER;
    }

    /** How far past the unjittered map edge a map hex reaches. */
    double reachBeyondMapBlocks() {
        return reachBeyondMapBlocks;
    }

    private static double[] bounds(List<HexOutline> outlines) {
        double[] bounds = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (HexOutline outline : outlines) {
            for (int point = 0; point < outline.blockX().length; point++) {
                bounds[0] = Math.min(bounds[0], outline.blockX()[point]);
                bounds[1] = Math.min(bounds[1], outline.blockZ()[point]);
                bounds[2] = Math.max(bounds[2], outline.blockX()[point]);
                bounds[3] = Math.max(bounds[3], outline.blockZ()[point]);
            }
        }
        return bounds;
    }

    private static double reachBeyondMap(List<HexOutline> outlines, HexBlockMapping mapping) {
        double reach = 0;
        for (HexOutline outline : outlines) {
            reach = Math.max(reach, outline.insideMap() ? reachOf(outline, mapping) : 0);
        }
        return reach;
    }

    private static double reachOf(HexOutline outline, HexBlockMapping mapping) {
        double reach = 0;
        for (int point = 0; point < outline.blockX().length; point++) {
            reach = Math.max(reach, Math.abs(outline.blockX()[point]) - mapping.extentXBlocks());
            reach = Math.max(reach, Math.abs(outline.blockZ()[point]) - mapping.extentZBlocks());
        }
        return reach;
    }

    private void fill(HexOutline outline) {
        double lowZ = Double.MAX_VALUE;
        double highZ = -Double.MAX_VALUE;
        for (double blockZ : outline.blockZ()) {
            lowZ = Math.min(lowZ, blockZ);
            highZ = Math.max(highZ, blockZ);
        }
        double[] crossings = new double[outline.blockX().length];
        int firstRow = Math.max(0, (int) Math.floor(lowZ / GRID_BLOCKS) - minRow);
        int lastRow = Math.min(depth - 1, (int) Math.ceil(highZ / GRID_BLOCKS) - minRow);
        for (int row = firstRow; row <= lastRow; row++) {
            fillRow(outline, row, crossings);
        }
    }

    private void fillRow(HexOutline outline, int row, double[] crossings) {
        double blockZ = blockZ(row);
        int count = 0;
        int points = outline.blockX().length;
        for (int point = 0; point < points; point++) {
            int next = (point + 1) % points;
            if ((outline.blockZ()[point] <= blockZ) != (outline.blockZ()[next] <= blockZ)) {
                crossings[count++] = crossing(outline, point, next, blockZ);
            }
        }
        Arrays.sort(crossings, 0, count);
        for (int pair = 0; pair + 1 < count; pair += 2) {
            fillSpan(outline, row, crossings[pair], crossings[pair + 1]);
        }
    }

    /** From the lower end, so both outlines of a shared side get the same value. */
    private static double crossing(HexOutline outline, int point, int next, double blockZ) {
        boolean pointIsLower = outline.blockZ()[point] < outline.blockZ()[next];
        int lower = pointIsLower ? point : next;
        int upper = pointIsLower ? next : point;
        double lowerX = outline.blockX()[lower];
        double lowerZ = outline.blockZ()[lower];
        return lowerX + (blockZ - lowerZ) * (outline.blockX()[upper] - lowerX) / (outline.blockZ()[upper] - lowerZ);
    }

    /** Samples whose centre lies in [from, to). */
    private void fillSpan(HexOutline outline, int row, double fromX, double toX) {
        int firstColumn = Math.max(0, (int) Math.ceil(fromX / GRID_BLOCKS) - minColumn);
        int lastColumn = Math.min(width - 1, (int) Math.ceil(toX / GRID_BLOCKS) - minColumn - 1);
        for (int column = firstColumn; column <= lastColumn; column++) {
            cells[row * width + column] = outline.cell();
        }
    }

    /** Scanline flood from a frame corner over every untaken sample it reaches. */
    private void markBeyond() {
        SampleStack stack = new SampleStack();
        stack.push(0);
        while (!stack.isEmpty()) {
            int sample = stack.pop();
            if (cells[sample] == UNFILLED) {
                markSpan(sample, stack);
            }
        }
    }

    /** Marks the untaken run through the sample and pushes the first sample of each untaken run above and below it. */
    private void markSpan(int sample, SampleStack stack) {
        int row = sample / width;
        int left = sample % width;
        int right = left;
        while (left > 0 && cells[row * width + left - 1] == UNFILLED) {
            left--;
        }
        while (right < width - 1 && cells[row * width + right + 1] == UNFILLED) {
            right++;
        }
        Arrays.fill(cells, row * width + left, row * width + right + 1, BEYOND);
        if (row > 0) {
            pushRunStarts(row - 1, left, right, stack);
        }
        if (row < depth - 1) {
            pushRunStarts(row + 1, left, right, stack);
        }
    }

    private void pushRunStarts(int row, int left, int right, SampleStack stack) {
        for (int column = left; column <= right; column++) {
            boolean startsRun = cells[row * width + column] == UNFILLED && (column == left || cells[row * width + column - 1] != UNFILLED);
            if (startsRun) {
                stack.push(row * width + column);
            }
        }
    }

    private void closeGaps() {
        for (int sample = 0; sample < cells.length; sample++) {
            if (cells[sample] == UNFILLED) {
                closeGap(sample);
            }
        }
    }

    /** Never on the free frame, which is beyond: every neighbour exists. */
    private void closeGap(int sample) {
        int column = sample % width;
        int row = sample / width;
        int[] neighbours = {sample - 1, sample + 1, sample - width, sample + width};
        int mapHex = HexOutline.BORDER;
        for (int neighbour : neighbours) {
            mapHex = cells[neighbour] >= 0 ? cells[neighbour] : mapHex;
        }
        if (mapHex != HexOutline.BORDER) {
            gapsNextToMap.add(new Gap((minColumn + column) * GRID_BLOCKS, (minRow + row) * GRID_BLOCKS, mapHex));
        }
        cells[sample] = mapHex;
    }

    private double blockZ(int row) {
        return (minRow + row) * GRID_BLOCKS;
    }

    /** Samples still to flood from; grows as needed. */
    private static final class SampleStack {

        private int[] samples = new int[FIRST_STACK];
        private int size;

        void push(int sample) {
            if (size == samples.length) {
                samples = Arrays.copyOf(samples, 2 * size);
            }
            samples[size++] = sample;
        }

        int pop() {
            return samples[--size];
        }

        boolean isEmpty() {
            return size == 0;
        }
    }
}
