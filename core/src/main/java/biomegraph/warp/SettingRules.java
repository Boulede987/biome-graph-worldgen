package biomegraph.warp;

/** Checks shared by the bend and jitter settings; NaN fails every comparison, so each check is written to fail on it. */
final class SettingRules {

    private SettingRules() {
    }

    static void requireFiniteNonNegative(String name, double value) {
        if (!(value >= 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number, not negative, got " + value);
        }
    }

    static void requireFinitePositive(String name, double value) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number above 0, got " + value);
        }
    }

    static void requireAtLeast(String name, int value, int minimum) {
        if (value < minimum) {
            throw new IllegalArgumentException(name + " must be at least " + minimum + ", got " + value);
        }
    }
}
