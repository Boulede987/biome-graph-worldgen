package biomegraph.hex;

/**
 * The 12 symmetries of a hex lattice: 6 rotations, then the same 6 after a mirror. Orientation 0 is
 * the identity. Applied about a centre cell, so a disc around that centre maps onto itself.
 */
public final class HexSymmetry {

    public static final int ORIENTATIONS = 12;
    private static final int ROTATIONS = 6;
    private static final int MAP_CENTRE_COLUMN = 0;
    private static final int MAP_CENTRE_ROW = 0;

    /** An offset from the centre in axial coordinates. */
    private record Offset(int column, int row) {

        /** 60 degrees: in axial coordinates (column, row) turns to (-row, column + row). */
        Offset turned() {
            return new Offset(-row, column + row);
        }

        Offset mirrored() {
            return new Offset(row, column);
        }
    }

    private HexSymmetry() {
    }

    /** The cell that {@code cell} lands on; throws when it lands outside the hexagon. */
    public static int orient(HexLattice lattice, int cell, int centre, int orientation) {
        requireOrientation(orientation);
        return orientChecked(lattice, cell, centre, orientation);
    }

    /** Where every cell of the whole hexagon lands, turned about its centre. */
    public static int[] wholeMap(HexLattice lattice, int orientation) {
        requireOrientation(orientation);
        int centre = lattice.cellAt(MAP_CENTRE_COLUMN, MAP_CENTRE_ROW);
        int[] landing = new int[lattice.cellCount()];
        for (int cell = 0; cell < landing.length; cell++) {
            landing[cell] = orientChecked(lattice, cell, centre, orientation);
        }
        return landing;
    }

    private static void requireOrientation(int orientation) {
        if (orientation < 0 || orientation >= ORIENTATIONS) {
            throw new IllegalArgumentException("orientation must be in [0, " + ORIENTATIONS + "), got " + orientation);
        }
    }

    private static int orientChecked(HexLattice lattice, int cell, int centre, int orientation) {
        Offset offset = new Offset(lattice.column(cell) - lattice.column(centre), lattice.row(cell) - lattice.row(centre));
        boolean isMirrored = orientation >= ROTATIONS;
        if (isMirrored) {
            offset = offset.mirrored();
        }
        for (int turn = 0; turn < orientation % ROTATIONS; turn++) {
            offset = offset.turned();
        }
        return lattice.cellAt(lattice.column(centre) + offset.column(), lattice.row(centre) + offset.row());
    }
}
