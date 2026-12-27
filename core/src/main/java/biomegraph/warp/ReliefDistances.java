package biomegraph.warp;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import biomegraph.graph.ReliefId;

/**
 * For each of some reliefs, the distance from any block column to that relief's nearest quart, read
 * from a nearest-quart field made once per world map (a distance transform over the raster), so long
 * distances cost no search per column. A column takes the nearest of the quarts its own and the 8
 * surrounding quarts point to, which matches a full search to within a block or so.
 */
public final class ReliefDistances {

    private static final double HALF_QUART_BLOCKS = CellRaster.QUART_BLOCKS / 2.0;
    private static final double HALF_BLOCK = 0.5;
    private static final int NO_QUART = -1;

    private final CellRaster raster;
    /** Per relief, for each quart (column + row * width), the index of its nearest quart of that relief. */
    private final Map<ReliefId, int[]> nearestQuart;

    private ReliefDistances(CellRaster raster, Map<ReliefId, int[]> nearestQuart) {
        this.raster = raster;
        this.nearestQuart = nearestQuart;
    }

    public static ReliefDistances of(WorldMap map, Set<ReliefId> reliefs) {
        Map<ReliefId, int[]> fields = new HashMap<>();
        for (ReliefId relief : reliefs) {
            fields.put(relief, NearestQuartField.of(map, relief));
        }
        return new ReliefDistances(map.raster(), fields);
    }

    /** Blocks from the column's centre to the edge of the relief's nearest quart; infinite when the map has none. */
    public double blocksTo(ReliefId relief, int blockX, int blockZ) {
        int[] field = nearestQuart.get(relief);
        if (field == null) {
            throw new IllegalArgumentException("no distances were made for relief " + relief + "; made for " + nearestQuart.keySet());
        }
        int column = Math.clamp(CellRaster.quartOf(blockX) - raster.minQuartX(), 0, raster.widthQuarts() - 1);
        int row = Math.clamp(CellRaster.quartOf(blockZ) - raster.minQuartZ(), 0, raster.depthQuarts() - 1);
        double nearest = Double.POSITIVE_INFINITY;
        for (int offsetRow = -1; offsetRow <= 1; offsetRow++) {
            nearest = Math.min(nearest, nearestInRow(field, blockX, blockZ, column, row + offsetRow));
        }
        return nearest;
    }

    private double nearestInRow(int[] field, int blockX, int blockZ, int column, int row) {
        if (row < 0 || row >= raster.depthQuarts()) {
            return Double.POSITIVE_INFINITY;
        }
        double nearest = Double.POSITIVE_INFINITY;
        for (int offsetColumn = -1; offsetColumn <= 1; offsetColumn++) {
            nearest = Math.min(nearest, blocksToPointedQuart(field, blockX, blockZ, column + offsetColumn, row));
        }
        return nearest;
    }

    private double blocksToPointedQuart(int[] field, int blockX, int blockZ, int column, int row) {
        if (column < 0 || column >= raster.widthQuarts()) {
            return Double.POSITIVE_INFINITY;
        }
        int pointed = field[column + row * raster.widthQuarts()];
        if (pointed == NO_QUART) {
            return Double.POSITIVE_INFINITY;
        }
        double centreX = CellRaster.quartCentre(raster.minQuartX() + pointed % raster.widthQuarts());
        double centreZ = CellRaster.quartCentre(raster.minQuartZ() + pointed / raster.widthQuarts());
        return Math.max(0, Math.hypot(centreX - (blockX + HALF_BLOCK), centreZ - (blockZ + HALF_BLOCK)) - HALF_QUART_BLOCKS);
    }

    /** Felzenszwalb and Huttenlocher's exact distance transform, keeping which quart is nearest. */
    private static final class NearestQuartField {

        private final int width;
        private final int depth;
        /** Per quart, the row of the nearest relief quart in its own column. */
        private final int[] nearestRowInColumn;

        private NearestQuartField(int width, int depth) {
            this.width = width;
            this.depth = depth;
            this.nearestRowInColumn = new int[width * depth];
        }

        static int[] of(WorldMap map, ReliefId relief) {
            CellRaster raster = map.raster();
            NearestQuartField field = new NearestQuartField(raster.widthQuarts(), raster.depthQuarts());
            for (int column = 0; column < field.width; column++) {
                field.fillColumn(map, relief, column);
            }
            int[] nearest = new int[field.width * field.depth];
            for (int row = 0; row < field.depth; row++) {
                field.fillRow(nearest, row);
            }
            return nearest;
        }

        private void fillColumn(WorldMap map, ReliefId relief, int column) {
            int last = NO_QUART;
            for (int row = 0; row < depth; row++) {
                if (map.reliefOfQuart(column, row).equals(relief)) {
                    last = row;
                }
                nearestRowInColumn[column + row * width] = last;
            }
            last = NO_QUART;
            for (int row = depth - 1; row >= 0; row--) {
                int index = column + row * width;
                if (nearestRowInColumn[index] == row) {
                    last = row;
                }
                nearestRowInColumn[index] = closerRow(row, nearestRowInColumn[index], last);
            }
        }

        private static int closerRow(int row, int above, int below) {
            if (above == NO_QUART) {
                return below;
            }
            if (below == NO_QUART) {
                return above;
            }
            return row - above <= below - row ? above : below;
        }

        /** Lower envelope of the parabolas (x - q)^2 + h(q)^2, h(q) the column distance at column q. */
        private void fillRow(int[] nearest, int row) {
            int[] envelope = new int[width];
            double[] starts = new double[width + 1];
            int count = 0;
            for (int column = 0; column < width; column++) {
                count = addParabola(row, column, envelope, starts, count);
            }
            fillFromEnvelope(nearest, row, envelope, starts, count);
        }

        private int addParabola(int row, int column, int[] envelope, double[] starts, int count) {
            if (nearestRowInColumn[column + row * width] == NO_QUART) {
                return count;
            }
            int kept = count;
            double start = Double.NEGATIVE_INFINITY;
            while (kept > 0) {
                start = intersection(row, envelope[kept - 1], column);
                if (start > starts[kept - 1]) {
                    break;
                }
                kept--;
            }
            envelope[kept] = column;
            starts[kept] = kept == 0 ? Double.NEGATIVE_INFINITY : start;
            starts[kept + 1] = Double.POSITIVE_INFINITY;
            return kept + 1;
        }

        private void fillFromEnvelope(int[] nearest, int row, int[] envelope, double[] starts, int count) {
            if (count == 0) {
                Arrays.fill(nearest, row * width, (row + 1) * width, NO_QUART);
                return;
            }
            int segment = 0;
            for (int column = 0; column < width; column++) {
                while (starts[segment + 1] < column) {
                    segment++;
                }
                int source = envelope[segment];
                nearest[column + row * width] = source + nearestRowInColumn[source + row * width] * width;
            }
        }

        private double intersection(int row, int left, int right) {
            double leftHeight = squared(row - nearestRowInColumn[left + row * width]);
            double rightHeight = squared(row - nearestRowInColumn[right + row * width]);
            return ((rightHeight + squared(right)) - (leftHeight + squared(left))) / (2.0 * (right - left));
        }

        private static double squared(double value) {
            return value * value;
        }
    }
}
