package biomegraph.layout;

import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.ShapeProfile;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.Perimeter;

/**
 * Shape rules on a region's outline, where perimeter = 6 * cells - 2 * internal edges (edges to the
 * outside count as outline). Compact: perimeter at most ratio * smallest possible, and every cell
 * has two same-region neighbours once the biome's minimum size reaches three hexes. Elongated:
 * perimeter at least ratio * smallest possible.
 */
public final class ShapeLimits {

    private static final int SIDES = 6;
    private static final int SIDES_PER_INTERNAL_EDGE = 2;
    public static final int SAME_REGION_NEIGHBOURS = 2;
    private static final int SMALLEST_REGION_WITH_NEIGHBOUR_RULE = 3;
    // Float noise must not round an exact bound the wrong way.
    private static final double ROUNDING_TOLERANCE = 1e-9;

    private ShapeLimits() {
    }

    public static int perimeter(int cells, int internalEdges) {
        return SIDES * cells - SIDES_PER_INTERNAL_EDGE * internalEdges;
    }

    /** How far the perimeter lies outside the allowed range; 0 when it fits. */
    public static int perimeterExcess(ShapeProfile shape, int cells, int perimeter) {
        return switch (shape) {
            case CompactShape compact -> Math.max(0, perimeter - largestCompactPerimeter(compact, cells));
            case ElongatedShape elongated -> Math.max(0, smallestElongatedPerimeter(elongated, cells) - perimeter);
        };
    }

    public static int largestCompactPerimeter(CompactShape shape, int cells) {
        return (int) Math.floor(shape.maxPerimeterRatio() * Perimeter.minimum(cells) + ROUNDING_TOLERANCE);
    }

    public static int smallestElongatedPerimeter(ElongatedShape shape, int cells) {
        return (int) Math.ceil(shape.minPerimeterRatio() * Perimeter.minimum(cells) - ROUNDING_TOLERANCE);
    }

    public static boolean needsNeighbourRule(ShapeProfile shape, HexCountRange hexCount) {
        return shape instanceof CompactShape && hexCount.min() >= SMALLEST_REGION_WITH_NEIGHBOUR_RULE;
    }
}
