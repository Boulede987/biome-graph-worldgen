package biomegraph.hex;

/** Counts on a hexagon-shaped map of radius R; distance 1 is the border ring touching the outside. */
public final class HexagonMap {

    private static final int RING_SIDES = 6;

    private HexagonMap() {
    }

    public static int cellCount(int radius) {
        requireNonNegative(radius);
        return 3 * radius * (radius + 1) + 1;
    }

    public static int borderRingSize(int radius) {
        requireNonNegative(radius);
        return RING_SIDES * radius;
    }

    /** Hexes at least {@code distance} steps from the outside: the hexagon shrunk by distance - 1 rings. */
    public static int cellsAtDistanceAtLeast(int radius, int distance) {
        int innerRadius = radius - (distance - 1);
        return innerRadius < 0 ? 0 : cellCount(innerRadius);
    }

    private static void requireNonNegative(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be >= 0, got " + radius);
        }
    }
}
