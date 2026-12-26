package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class WarpSettingsTest {

    @Test
    void scalesMustDecrease() {
        assertThrows(IllegalArgumentException.class, () -> WarpSettings.WORLD.withScales(List.of(0.5, 1.0)));
        assertThrows(IllegalArgumentException.class, () -> WarpSettings.WORLD.withScales(List.of(0.5, 0.5)));
    }

    @Test
    void atLeastOneNonNegativeScaleIsNeeded() {
        assertThrows(IllegalArgumentException.class, () -> WarpSettings.WORLD.withScales(List.of()));
        assertThrows(IllegalArgumentException.class, () -> WarpSettings.WORLD.withScales(List.of(-1.0)));
    }

    @Test
    void wavelengthsMustBeOrdered() {
        assertThrows(IllegalArgumentException.class, () -> new WarpSettings(40, 100, 50, 0.8, 8, 10, JitterSettings.WORLD, List.of(1.0)));
    }

    @Test
    void jitterDistancesMustNotBeNegative() {
        assertThrows(IllegalArgumentException.class, () -> new JitterSettings(4, -1, 20, 3));
        assertThrows(IllegalArgumentException.class, () -> new JitterSettings(4, 28, -1, 3));
    }

    @Test
    void countsMustBeAtLeastOne() {
        assertMessageNames("0", () -> new WarpSettings(0, 40, 1_200, 0.8, 8, 10, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("0", () -> new WarpSettings(40, 40, 1_200, 0.8, 0, 10, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("0", () -> new JitterSettings(0, 28, 20, 3));
        assertMessageNames("-1", () -> new JitterSettings(4, 28, 20, -1));
    }

    @Test
    void numbersMustBeFiniteAndNotNegative() {
        assertMessageNames("NaN", () -> new WarpSettings(40, 40, 1_200, Double.NaN, 8, 10, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("-1.0", () -> new WarpSettings(40, 40, 1_200, 0.8, 8, -1, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("Infinity", () -> new WarpSettings(40, 40, Double.POSITIVE_INFINITY, 0.8, 8, 10, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("0.0", () -> new WarpSettings(40, 0, 1_200, 0.8, 8, 10, JitterSettings.WORLD, List.of(1.0)));
        assertMessageNames("NaN", () -> WarpSettings.WORLD.withScales(List.of(Double.NaN)));
        assertMessageNames("NaN", () -> new JitterSettings(4, Double.NaN, 20, 3));
        assertMessageNames("Infinity", () -> new JitterSettings(4, 28, Double.POSITIVE_INFINITY, 3));
    }

    @Test
    void aBendNeedsAFiniteStrength() {
        assertMessageNames("NaN", () -> BorderWarp.of(1, Double.NaN, WarpSettings.WORLD));
        assertMessageNames("-5.0", () -> BorderWarp.of(1, -5, WarpSettings.WORLD));
    }

    @Test
    void scalingJitterScalesBothDistances() {
        JitterSettings half = new JitterSettings(4, 28, 20, 3).scaled(0.5);

        assertEquals(new JitterSettings(4, 14, 10, 3), half);
    }

    private static void assertMessageNames(String value, Executable building) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, building);

        assertTrue(error.getMessage().contains(value), error.getMessage());
    }
}
