package biomegraph.warp;

/**
 * A sine from a table with linear interpolation: plain double arithmetic, so the same result on every
 * machine, and several times faster than StrictMath, which the border bend calls billions of times.
 * Off by at most 3e-7.
 */
final class DeterministicSine {

    private static final int TABLE_SIZE = 1 << 12;
    private static final int INDEX_MASK = TABLE_SIZE - 1;
    private static final double TURN = 2 * Math.PI;
    /** One entry past the last, so interpolation never wraps. */
    private static final double[] TABLE = table();

    private DeterministicSine() {
    }

    static double sin(double radians) {
        double turns = radians / TURN;
        double position = (turns - Math.floor(turns)) * TABLE_SIZE;
        int whole = (int) position;
        double fraction = position - whole;
        int index = whole & INDEX_MASK;
        return TABLE[index] + fraction * (TABLE[index + 1] - TABLE[index]);
    }

    private static double[] table() {
        double[] table = new double[TABLE_SIZE + 1];
        for (int index = 0; index <= TABLE_SIZE; index++) {
            table[index] = StrictMath.sin(TURN * index / TABLE_SIZE);
        }
        return table;
    }
}
