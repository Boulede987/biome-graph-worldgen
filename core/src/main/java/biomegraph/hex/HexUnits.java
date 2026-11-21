package biomegraph.hex;

import biomegraph.graph.WidthRange;

/** Block measures to hex counts; one hex is {@value #HEX_WIDTH_BLOCKS} blocks across corners. */
public final class HexUnits {

    public static final int HEX_WIDTH_BLOCKS = 100;
    private static final double ACROSS_FLATS_BLOCKS = HEX_WIDTH_BLOCKS * Math.sqrt(3) / 2;
    // Float noise must not drop an exact square (300 blocks = 9.000000001 hexes).
    private static final double ROUNDING_TOLERANCE = 1e-9;

    private HexUnits() {
    }

    /** A region W blocks wide covers (W / hex width)^2 hexes; min rounds up, max rounds down. */
    public static HexCountRange hexCount(WidthRange width) {
        return new HexCountRange(
            (int) Math.ceil(squaredHexWidths(width.minBlocks()) - ROUNDING_TOLERANCE),
            (int) Math.floor(squaredHexWidths(width.maxBlocks()) + ROUNDING_TOLERANCE)
        );
    }

    public static int maxWidthHexes(int blocks) {
        return (int) Math.floor(blocks / ACROSS_FLATS_BLOCKS + ROUNDING_TOLERANCE);
    }

    private static double squaredHexWidths(int blocks) {
        double hexWidths = (double) blocks / HEX_WIDTH_BLOCKS;
        return hexWidths * hexWidths;
    }
}
