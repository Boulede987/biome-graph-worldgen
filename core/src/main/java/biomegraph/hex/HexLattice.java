package biomegraph.hex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cells of a hexagon of radius R in axial coordinates (column, row), indexed row by row so the order is
 * the same on every run. Distance 1 is the rim, which touches the outside.
 */
public final class HexLattice {

    private static final int[][] DIRECTIONS = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
    private static final int SIDES = DIRECTIONS.length;

    private final int radius;
    private final int[][] coordinates;
    private final int[][] neighbours;
    private final Map<Long, Integer> indexByCoordinate;

    private HexLattice(int radius, int[][] coordinates, int[][] neighbours, Map<Long, Integer> indexByCoordinate) {
        this.radius = radius;
        this.coordinates = coordinates;
        this.neighbours = neighbours;
        this.indexByCoordinate = indexByCoordinate;
    }

    public static HexLattice of(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be >= 0, got " + radius);
        }
        int[][] coordinates = coordinatesOf(radius);
        Map<Long, Integer> indexByCoordinate = new HashMap<>();
        for (int cell = 0; cell < coordinates.length; cell++) {
            indexByCoordinate.put(key(coordinates[cell][0], coordinates[cell][1]), cell);
        }
        int[][] neighbours = new int[coordinates.length][];
        for (int cell = 0; cell < coordinates.length; cell++) {
            neighbours[cell] = neighboursOf(coordinates[cell], indexByCoordinate);
        }
        return new HexLattice(radius, coordinates, neighbours, Map.copyOf(indexByCoordinate));
    }

    public int radius() {
        return radius;
    }

    public int cellCount() {
        return coordinates.length;
    }

    public int[] neighbours(int cell) {
        return neighbours[cell].clone();
    }

    /** Axial column of a cell; the centre is 0. */
    int column(int cell) {
        return coordinatesOfCell(cell)[0];
    }

    /** Axial row of a cell; the centre is 0. */
    int row(int cell) {
        return coordinatesOfCell(cell)[1];
    }

    private int[] coordinatesOfCell(int cell) {
        if (cell < 0 || cell >= coordinates.length) {
            throw new IllegalArgumentException("cell " + cell + " is outside the radius-" + radius + " hexagon of " + coordinates.length + " cells");
        }
        return coordinates[cell];
    }

    /** Index of the cell at axial (column, row); the centre is (0, 0). */
    public int cellAt(int column, int row) {
        Integer cell = indexByCoordinate.get(key(column, row));
        if (cell == null) {
            throw new IllegalArgumentException("(" + column + ", " + row + ") is outside the radius-" + radius + " hexagon");
        }
        return cell;
    }

    /** 1 on the rim, R + 1 at the centre. */
    public int distanceFromOutside(int cell) {
        return radius + 1 - steps(coordinates[cell][0], coordinates[cell][1]);
    }

    /** Fewest neighbour steps between two cells. */
    public int distance(int first, int second) {
        return steps(coordinates[first][0] - coordinates[second][0], coordinates[first][1] - coordinates[second][1]);
    }

    /** Fewest neighbour steps from the centre to an axial offset. */
    public static int steps(int columnOffset, int rowOffset) {
        return (int) steps((double) columnOffset, rowOffset);
    }

    /**
     * The axial step to the neighbour whose centre lies {@code sixthTurns} times 60 degrees from +x,
     * turning from +x toward +z (pointy-top hexes, row along +z).
     */
    public static int[] stepAt(int sixthTurns) {
        return DIRECTIONS[Math.floorMod(-sixthTurns, SIDES)].clone();
    }

    /** Fewest neighbour steps from the centre to an axial offset, fractional offsets included. */
    static double steps(double columnOffset, double rowOffset) {
        return Math.max(Math.abs(columnOffset), Math.max(Math.abs(rowOffset), Math.abs(columnOffset + rowOffset)));
    }

    /** Cells of a hexagon of this radius, without building it. */
    public static int cellCount(int radius) {
        return 3 * radius * (radius + 1) + 1;
    }

    /** Sides of the cell facing the outside border: 3 at corners, 2 on the rim, 0 inside. */
    public int outsideEdgeCount(int cell) {
        return SIDES - neighbours[cell].length;
    }

    private static int[][] coordinatesOf(int radius) {
        List<int[]> cells = new ArrayList<>();
        for (int row = -radius; row <= radius; row++) {
            addRow(cells, radius, row);
        }
        return cells.toArray(int[][]::new);
    }

    private static void addRow(List<int[]> cells, int radius, int row) {
        int firstColumn = Math.max(-radius, -radius - row);
        int lastColumn = Math.min(radius, radius - row);
        for (int column = firstColumn; column <= lastColumn; column++) {
            cells.add(new int[] {column, row});
        }
    }

    private static int[] neighboursOf(int[] coordinate, Map<Long, Integer> indexByCoordinate) {
        return Arrays.stream(DIRECTIONS)
            .map(direction -> indexByCoordinate.get(key(coordinate[0] + direction[0], coordinate[1] + direction[1])))
            .filter(neighbour -> neighbour != null)
            .mapToInt(Integer::intValue)
            .toArray();
    }

    private static long key(int column, int row) {
        return ((long) column << Integer.SIZE) ^ Integer.toUnsignedLong(row);
    }
}
