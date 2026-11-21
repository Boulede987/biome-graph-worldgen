package biomegraph.hex;

/** Edge counts of an n-hex region's outline. */
public final class Perimeter {

    private Perimeter() {
    }

    /** Smallest outline any n-hex region can have: 2 * ceil(sqrt(12n - 3)). */
    public static int minimum(int cells) {
        requirePositive(cells);
        return 2 * ceilSqrt(12 * cells - 3);
    }

    /** Largest outline: a straight line of n hexes. */
    public static int straightLine(int cells) {
        requirePositive(cells);
        return 4 * cells + 2;
    }

    private static int ceilSqrt(int value) {
        int root = (int) Math.sqrt(value);
        while (root * root < value) {
            root++;
        }
        while (root > 0 && (root - 1) * (root - 1) >= value) {
            root--;
        }
        return root;
    }

    private static void requirePositive(int cells) {
        if (cells <= 0) {
            throw new IllegalArgumentException("a region has at least one hex, got " + cells);
        }
    }
}
