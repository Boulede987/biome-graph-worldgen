package biomegraph.hex;

/**
 * Places the hex map on the block grid: pointy-top hexes of a given width, the centre hex on block
 * (0, 0), axial column along +x and row along +z. A block beyond the map edge takes the rim hex on
 * the line toward the centre, so the edge biomes extend outward without new contacts.
 */
public final class HexBlockMapping {

    /** Hex width of every world (design decision 2026-11-16). */
    public static final int STANDARD_HEX_WIDTH_BLOCKS = 100;
    /** Below 2 blocks a hex centre can round onto its neighbour. */
    private static final int MINIMUM_HEX_WIDTH_BLOCKS = 2;
    private static final double ROW_SPACING_PER_WIDTH = Math.sqrt(3) / 2;
    /** Centre to corner, and so side length, of a pointy-top hex of width 1. */
    private static final double CORNER_DISTANCE_PER_WIDTH = 1 / Math.sqrt(3);
    private static final double HALF = 0.5;

    private final HexLattice lattice;
    private final int hexWidthBlocks;

    public HexBlockMapping(int radius, int hexWidthBlocks) {
        if (hexWidthBlocks < MINIMUM_HEX_WIDTH_BLOCKS) {
            throw new IllegalArgumentException("a hex must be at least " + MINIMUM_HEX_WIDTH_BLOCKS + " blocks wide, got " + hexWidthBlocks);
        }
        this.lattice = HexLattice.of(radius);
        this.hexWidthBlocks = hexWidthBlocks;
    }

    public static HexBlockMapping standard(int radius) {
        return new HexBlockMapping(radius, STANDARD_HEX_WIDTH_BLOCKS);
    }

    public int cellAt(int blockX, int blockZ) {
        return cellAt((double) blockX, blockZ);
    }

    /** As {@link #cellAt(int, int)} for a point between blocks, such as one moved by a border bend. */
    public int cellAt(double blockX, double blockZ) {
        double row = rowOf(blockZ);
        double column = columnOf(blockX, row);
        AxialHex nearest = AxialHex.rounded(column, row);
        if (nearest.steps() <= lattice.radius()) {
            return lattice.cellAt(nearest.column(), nearest.row());
        }
        return rimCellToward(column, row, blockX, blockZ);
    }

    /**
     * The rim hex on the line from the map centre through the point, wherever the point lies but at the
     * centre itself: the border hex a point of the endless border reads, also where a jittered border
     * reaches inside the unjittered map edge.
     */
    public int rimCellAt(double blockX, double blockZ) {
        double row = rowOf(blockZ);
        double column = columnOf(blockX, row);
        if (HexLattice.steps(column, row) == 0) {
            throw new IllegalArgumentException("block " + blockX + ", " + blockZ + " is the map centre, which lies on no line to one rim hex");
        }
        return rimCellToward(column, row, blockX, blockZ);
    }

    /** Whether the point lies in a hex of the map, not in the endless border beyond it. */
    public boolean isInsideMap(double blockX, double blockZ) {
        double row = rowOf(blockZ);
        return AxialHex.rounded(columnOf(blockX, row), row).steps() <= lattice.radius();
    }

    /** Farthest x of the map from block 0: the side of the outermost hexes. */
    public double extentXBlocks() {
        return hexWidthBlocks * (lattice.radius() + HALF);
    }

    /** Farthest z of the map from block 0: the outer corner of the top and bottom rows. */
    public double extentZBlocks() {
        return hexWidthBlocks * (ROW_SPACING_PER_WIDTH * lattice.radius() + CORNER_DISTANCE_PER_WIDTH);
    }

    public int radius() {
        return lattice.radius();
    }

    public int hexWidthBlocks() {
        return hexWidthBlocks;
    }

    /** Area of one hex in square blocks. */
    public double hexAreaBlocks() {
        return ROW_SPACING_PER_WIDTH * hexWidthBlocks * hexWidthBlocks;
    }

    /** Length of one hex side in blocks. */
    public double hexSideBlocks() {
        return hexWidthBlocks * CORNER_DISTANCE_PER_WIDTH;
    }

    private double rowOf(double blockZ) {
        return blockZ / (hexWidthBlocks * ROW_SPACING_PER_WIDTH);
    }

    private double columnOf(double blockX, double row) {
        return blockX / hexWidthBlocks - row / 2;
    }

    /** The block column nearest the centre of a cell. */
    public BlockColumn centreOf(int cell) {
        int row = lattice.row(cell);
        return new BlockColumn((int) Math.round(centreXBlocks(lattice.column(cell), row)), (int) Math.round(centreZBlocks(row)));
    }

    /** Exact x of the centre of the hex at axial (column, row), also beyond the map. */
    public double centreXBlocks(int column, int row) {
        return hexWidthBlocks * (column + row * HALF);
    }

    /** Exact z of the centre of every hex in axial row {@code row}. */
    public double centreZBlocks(int row) {
        return hexWidthBlocks * ROW_SPACING_PER_WIDTH * row;
    }

    /** Beyond the map: the rim hex where the line from the block to the centre crosses the rim. */
    private int rimCellToward(double column, double row, double blockX, double blockZ) {
        double scale = lattice.radius() / HexLattice.steps(column, row);
        AxialHex rim = AxialHex.rounded(column * scale, row * scale);
        if (rim.steps() > lattice.radius()) {
            throw new IllegalStateException("block " + blockX + ", " + blockZ + " rounded to hex (" + rim.column() + ", " + rim.row()
                + "), outside radius " + lattice.radius() + " at width " + hexWidthBlocks);
        }
        return lattice.cellAt(rim.column(), rim.row());
    }

    private record AxialHex(int column, int row) {

        /** Cube rounding: round all three cube coordinates, then rebuild the one that moved most from the other two. */
        static AxialHex rounded(double column, double row) {
            double third = -column - row;
            long roundedColumn = Math.round(column);
            long roundedRow = Math.round(row);
            long roundedThird = Math.round(third);
            double columnShift = Math.abs(roundedColumn - column);
            double rowShift = Math.abs(roundedRow - row);
            double thirdShift = Math.abs(roundedThird - third);
            if (columnShift > rowShift && columnShift > thirdShift) {
                roundedColumn = -roundedRow - roundedThird;
            } else if (rowShift > thirdShift) {
                roundedRow = -roundedColumn - roundedThird;
            }
            return new AxialHex((int) roundedColumn, (int) roundedRow);
        }

        double steps() {
            return HexLattice.steps(column, row);
        }
    }
}
