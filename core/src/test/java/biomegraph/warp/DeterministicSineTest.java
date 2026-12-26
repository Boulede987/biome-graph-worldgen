package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DeterministicSineTest {

    private static final double TOLERANCE = 3e-7;
    private static final int SAMPLES = 100_000;
    private static final double RANGE_RADIANS = 1_000;

    @Test
    void matchesTheSineAcrossALargeRangeOfBothSigns() {
        for (int sample = 0; sample <= SAMPLES; sample++) {
            assertMatches(-RANGE_RADIANS + 2 * RANGE_RADIANS * sample / SAMPLES);
        }
    }

    @Test
    void matchesAtWholeTurnsAndJustBelowZero() {
        assertMatches(0);
        assertMatches(2 * Math.PI);
        assertMatches(-1e-300);
        assertMatches(-2 * Math.PI * 1e6);
    }

    private static void assertMatches(double radians) {
        assertEquals(StrictMath.sin(radians), DeterministicSine.sin(radians), TOLERANCE, "at " + radians);
    }
}
