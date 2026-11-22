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
    private final List<HexEdge> edges;
    private final Map<Long, Integer> indexByCoordinate;

    private HexLattice(int radius, int[][] coordinates, int[][] neighbours, List<HexEdge> edges, Map<Long, Integer> indexByCoordinate) {
        this.radius = radius;
        this.coordinates = coordinates;
        this.neighbours = neighbours;
        this.edges = edges;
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
        List<HexEdge> edges = new ArrayList<>();
        for (int cell = 0; cell < coordinates.length; cell++) {
            linkCell(cell, coordinates, indexByCoordinate, neighbours, edges);
        }
        return new HexLattice(radius, coordinates, neighbours, List.copyOf(edges), Map.copyOf(indexByCoordinate));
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

    /** Index of the cell at axial (column, row); the centre is (0, 0). */
    public int cellAt(int column, int row) {
        Integer cell = indexByCoordinate.get(key(column, row));
        if (cell == null) {
            throw new IllegalArgumentException("(" + column + ", " + row + ") is outside the radius-" + radius + " hexagon");
        }
        return cell;
    }

    public List<HexEdge> edges() {
        return edges;
    }

    /** 1 on the rim, R + 1 at the centre. */
    public int distanceFromOutside(int cell) {
        int column = coordinates[cell][0];
        int row = coordinates[cell][1];
        int ringFromCentre = Math.max(Math.abs(column), Math.max(Math.abs(row), Math.abs(column + row)));
        return radius + 1 - ringFromCentre;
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

    private static void linkCell(int cell, int[][] coordinates, Map<Long, Integer> indexByCoordinate, int[][] neighbours, List<HexEdge> edges) {
        neighbours[cell] = neighboursOf(coordinates[cell], indexByCoordinate);
        addEdgesFrom(cell, neighbours[cell], edges);
    }

    private static int[] neighboursOf(int[] coordinate, Map<Long, Integer> indexByCoordinate) {
        return Arrays.stream(DIRECTIONS)
            .map(direction -> indexByCoordinate.get(key(coordinate[0] + direction[0], coordinate[1] + direction[1])))
            .filter(neighbour -> neighbour != null)
            .mapToInt(Integer::intValue)
            .toArray();
    }

    private static void addEdgesFrom(int cell, int[] cellNeighbours, List<HexEdge> edges) {
        Arrays.stream(cellNeighbours).filter(neighbour -> neighbour > cell).forEach(neighbour -> edges.add(new HexEdge(cell, neighbour)));
    }

    private static long key(int column, int row) {
        return ((long) column << Integer.SIZE) ^ Integer.toUnsignedLong(row);
    }
}
