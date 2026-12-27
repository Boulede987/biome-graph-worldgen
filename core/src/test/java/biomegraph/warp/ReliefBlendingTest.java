package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReliefBlendingTest {

    private static final int BLEND_BLOCKS = 24;
    private static final int MOUNTAIN_BLEND_BLOCKS = 64;
    private static final int NO_RISE = 0;
    private static final int PEAKS_RISE_BLOCKS = 96;
    private static final int SLOPES_RISE_BLOCKS = 64;
    private static final int BASE_HEIGHT = 63;
    private static final double UNSCALED = 1;
    private static final double PEAKS_HEIGHT_SCALE = 1.8;
    private static final ReliefBlending FLAT = new ReliefBlending(BLEND_BLOCKS, NO_RISE, BASE_HEIGHT, UNSCALED);
    private static final ReliefBlending PEAKS = new ReliefBlending(MOUNTAIN_BLEND_BLOCKS, PEAKS_RISE_BLOCKS, BASE_HEIGHT, PEAKS_HEIGHT_SCALE);
    private static final ReliefBlending SLOPES = new ReliefBlending(MOUNTAIN_BLEND_BLOCKS, SLOPES_RISE_BLOCKS, BASE_HEIGHT, UNSCALED);

    @Test
    void aNegativeBlendWidthIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new ReliefBlending(-1, NO_RISE, BASE_HEIGHT, UNSCALED));

        assertTrue(error.getMessage().contains("blend width") && error.getMessage().contains("-1"), error.getMessage());
    }

    @Test
    void aNegativeRiseIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new ReliefBlending(BLEND_BLOCKS, -5, BASE_HEIGHT, UNSCALED));

        assertTrue(error.getMessage().contains("rise distance") && error.getMessage().contains("-5"), error.getMessage());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
    void aHeightScaleThatIsNotFiniteAndPositiveIsRejected(double heightScale) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new ReliefBlending(BLEND_BLOCKS, NO_RISE, BASE_HEIGHT, heightScale));

        assertTrue(error.getMessage().contains("height scale") && error.getMessage().contains(String.valueOf(heightScale)), error.getMessage());
    }

    @Test
    void aReliefWithARiseDistanceRises() {
        assertTrue(PEAKS.rises());
    }

    @Test
    void aReliefWithoutARiseDistanceDoesNotRise() {
        assertFalse(FLAT.rises());
    }

    @Test
    void aRisingReliefRisesOutOfAReliefThatDoesNotRise() {
        assertTrue(PEAKS.risesOutOf(FLAT));
    }

    @Test
    void aRisingReliefRisesOutOfALowerRisingOne() {
        assertTrue(PEAKS.risesOutOf(SLOPES));
    }

    @Test
    void aRisingReliefDoesNotRiseOutOfATallerOne() {
        assertFalse(SLOPES.risesOutOf(PEAKS));
    }

    @Test
    void aRisingReliefDoesNotRiseOutOfOneAsTall() {
        assertFalse(SLOPES.risesOutOf(new ReliefBlending(MOUNTAIN_BLEND_BLOCKS, SLOPES_RISE_BLOCKS, BASE_HEIGHT, UNSCALED)));
    }

    @Test
    void aReliefThatDoesNotRiseRisesOutOfNothing() {
        assertFalse(FLAT.risesOutOf(FLAT));
    }
}
