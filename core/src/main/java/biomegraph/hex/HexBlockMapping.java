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
        double row = blockZ / (hexWidthBlocks * ROW_SPACING_PER_WIDTH);
        double column = (double) blockX / hexWidthBlocks - row / 2;
        AxialHex nearest = AxialHex.rounded(column, row);
        if (nearest.steps() <= lattice.radius()) {
            return lattice.cellAt(nearest.column(), nearest.row());
        }
        return rimCellToward(column, row, blockX, blockZ);
    }

    /** The block column nearest the centre of a cell. */
    public BlockColumn centreOf(int cell) {
        double blockX = hexWidthBlocks * (lattice.column(cell) + lattice.row(cell) / 2.0);
        double blockZ = hexWidthBlocks * ROW_SPACING_PER_WIDTH * lattice.row(cell);
        return new BlockColumn((int) Math.round(blockX), (int) Math.round(blockZ));
    }

    /** Beyond the map: the rim hex where the line from the block to the centre crosses the rim. */
    private int rimCellToward(double column, double row, int blockX, int blockZ) {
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
