package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReliefColumnTest {

    private static final int BASE = 63;
    private static final double HALF_SCALE = 0.5;
    private static final int OFFSET_BLOCKS = 10;
    private static final double TOLERANCE = 1e-9;

    @Test
    void aSquashedReliefIsReadFartherFromTheBase() {
        ReliefColumn column = new ReliefColumn(1);
        column.set(0, 1, HALF_SCALE, BASE);

        assertEquals(BASE + OFFSET_BLOCKS / HALF_SCALE, column.sampledHeight(0, BASE + OFFSET_BLOCKS), TOLERANCE);
        assertEquals(BASE - OFFSET_BLOCKS / HALF_SCALE, column.sampledHeight(0, BASE - OFFSET_BLOCKS), TOLERANCE);
    }

    @Test
    void weightsAreNormalisedByTheirTotal() {
        ReliefColumn column = new ReliefColumn(2);
        column.set(0, 1, 1, BASE);
        column.set(1, 3, 1, BASE);

        column.normaliseWeights(4);

        assertEquals(0.25, column.weight(0), TOLERANCE);
        assertEquals(0.75, column.weight(1), TOLERANCE);
    }
}
