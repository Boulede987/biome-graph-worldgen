package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.ShapeProfile;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.Perimeter;
import biomegraph.layout.ShapeLimits;

/**
 * Bounds on the total perimeter of k regions holding A hexes, without knowing the split. Lower
 * bounds use 2 * sqrt(12n - 3), which is concave and never above the smallest outline of n hexes: for
 * a concave function the total over any split is smallest when k - 1 regions take the smallest size
 * and one takes the rest. Upper bound (compact): the lines of the concave majorant of the per-region
 * limit, summed over the regions, are linear in A and k.
 */
public final class PerimeterBounds {

    private static final int STRAIGHT_LINE_PER_HEX = 4;
    private static final int STRAIGHT_LINE_PER_REGION = 2;
    private static final int GEOMETRY_SMALLEST_REGION = 1;
    private static final int OUTLINE_PER_ROOT = 2;
    private static final double PLAIN_OUTLINE_RATIO = 1;
    private static final int ROOT_HEX_FACTOR = 12;
    private static final int ROOT_OFFSET = 3;
    // Keeps float noise from lifting a bound above an exact integer limit.
    private static final double ROUNDING_TOLERANCE = 1e-6;

    private final ShapeProfile shape;
    private final int cells;
    private final int sizeSmallestRegion;
    private final int[] minimumByCells;
    private final int[] stretchedByCells;
    private final List<CeilingLine> compactCeiling;

    /** {@code denominator * perimeter <= perArea * A + perCopy * k} for every split. */
    public record CeilingLine(long denominator, long perArea, long perCopy) {
    }

    private PerimeterBounds(ShapeProfile shape, int cells, int sizeSmallestRegion) {
        this.shape = shape;
        this.cells = cells;
        this.sizeSmallestRegion = sizeSmallestRegion;
        this.minimumByCells = tabulate(cells, size -> concaveFloor(PLAIN_OUTLINE_RATIO, size));
        this.stretchedByCells = shape instanceof ElongatedShape elongated
            ? tabulate(cells, size -> concaveFloor(elongated.minPerimeterRatio(), size))
            : new int[0];
        this.compactCeiling = shape instanceof CompactShape compact ? ceilingOf(compactLimits(compact, cells)) : List.of();
    }

    /** Bounds for a biome on a map of {@code cells} hexes; the lower bounds take regions of 1 hex or of the size minimum. */
    public static PerimeterBounds of(ShapeProfile shape, HexCountRange range, int cells) {
        return new PerimeterBounds(shape, cells, Math.min(cells, Math.max(GEOMETRY_SMALLEST_REGION, range.min())));
    }

    public int sizeSmallestRegion() {
        return sizeSmallestRegion;
    }

    /** Index n: a floor of 2 * sqrt(12n - 3), at most the smallest outline of an n-hex region; index 0 unused. */
    public int[] minimumByCells() {
        return minimumByCells.clone();
    }

    /** Index n: a floor of ratio * 2 * sqrt(12n - 3), at most the smallest elongated outline; empty for a compact shape. */
    public int[] stretchedByCells() {
        return stretchedByCells.clone();
    }

    public List<CeilingLine> compactCeiling() {
        return compactCeiling;
    }

    public int lowest(int copies, int area, int smallest) {
        return extremeSplit(minimumByCells, copies, area, smallest);
    }

    public int lowestStretched(int copies, int area, int smallest) {
        if (stretchedByCells.length == 0) {
            throw new IllegalStateException("shape " + shape + " is not elongated");
        }
        return extremeSplit(stretchedByCells, copies, area, smallest);
    }

    /** Largest total any split allows: k straight lines, capped by the compact ceiling. */
    public int highest(int copies, int area) {
        long highest = (long) STRAIGHT_LINE_PER_HEX * area + (long) STRAIGHT_LINE_PER_REGION * copies;
        for (CeilingLine line : compactCeiling) {
            highest = Math.min(highest, Math.floorDiv(line.perArea() * area + line.perCopy() * copies, line.denominator()));
        }
        return Math.toIntExact(highest);
    }

    private int extremeSplit(int[] perRegion, int copies, int area, int smallest) {
        requireCheckedSmallest(smallest);
        if (copies < 1 || area > cells) {
            throw new IllegalArgumentException(copies + " regions cannot hold " + area + " of " + cells + " hexes");
        }
        int rest = area - Math.multiplyExact(copies - 1, smallest);
        if (rest < smallest) {
            throw new IllegalArgumentException(copies + " regions of at least " + smallest + " hexes cannot hold " + area + " of " + cells + " hexes");
        }
        return (copies - 1) * perRegion[smallest] + perRegion[rest];
    }

    private void requireCheckedSmallest(int smallest) {
        if (smallest != GEOMETRY_SMALLEST_REGION && smallest != sizeSmallestRegion) {
            throw new IllegalArgumentException("lower bounds are checked for regions of " + GEOMETRY_SMALLEST_REGION + " or "
                + sizeSmallestRegion + " hexes, got " + smallest);
        }
    }

    private static int concaveFloor(double ratio, int size) {
        return (int) Math.floor(ratio * OUTLINE_PER_ROOT * Math.sqrt(ROOT_HEX_FACTOR * size - ROOT_OFFSET) - ROUNDING_TOLERANCE);
    }

    private static int[] tabulate(int cells, IntUnaryOperator perRegion) {
        int[] table = new int[cells + 1];
        for (int size = 1; size <= cells; size++) {
            table[size] = perRegion.applyAsInt(size);
        }
        return table;
    }

    private static int[] compactLimits(CompactShape compact, int cells) {
        return tabulate(cells, size -> Math.min(ShapeLimits.largestCompactPerimeter(compact, size), Perimeter.straightLine(size)));
    }

    /** Lines through consecutive points of the upper hull of (n, limit(n)); each lies above every point. */
    private static List<CeilingLine> ceilingOf(int[] limits) {
        List<Integer> hull = upperHull(limits);
        List<CeilingLine> lines = new ArrayList<>();
        if (hull.size() == 1) {
            lines.add(new CeilingLine(1, 0, limits[hull.get(0)]));
        }
        for (int index = 0; index + 1 < hull.size(); index++) {
            lines.add(lineThrough(hull.get(index), limits[hull.get(index)], hull.get(index + 1), limits[hull.get(index + 1)]));
        }
        return List.copyOf(lines);
    }

    /** run * y = rise * x + (y1 * run - rise * x1); summed over the regions, x becomes A and the constant counts once per region. */
    private static CeilingLine lineThrough(int x1, int y1, int x2, int y2) {
        long run = x2 - x1;
        long rise = y2 - y1;
        return new CeilingLine(run, rise, y1 * run - rise * x1);
    }

    private static List<Integer> upperHull(int[] limits) {
        List<Integer> hull = new ArrayList<>();
        for (int size = 1; size < limits.length; size++) {
            while (hull.size() >= 2 && !turnsRight(hull.get(hull.size() - 2), hull.get(hull.size() - 1), size, limits)) {
                hull.remove(hull.size() - 1);
            }
            hull.add(size);
        }
        return hull;
    }

    /** A strict right turn keeps the middle point on the upper hull. */
    private static boolean turnsRight(int first, int middle, int last, int[] limits) {
        long cross = (long) (middle - first) * (limits[last] - limits[first]) - (long) (limits[middle] - limits[first]) * (last - first);
        return cross < 0;
    }
}
