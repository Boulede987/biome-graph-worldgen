package biomegraph.warp;

import java.util.List;

/**
 * A layout's borders shaped at one scale of the bend and jitter, and what that broke; usable only when
 * {@code violations} is empty. {@code strongerScalesRejected} says why each stronger scale tried first was not used.
 */
public record BentWorld(CellRaster raster, double scale, List<BendViolation> violations, List<String> strongerScalesRejected) {

    public BentWorld {
        violations = List.copyOf(violations);
        strongerScalesRejected = List.copyOf(strongerScalesRejected);
    }

    BentWorld afterRejecting(List<String> stronger) {
        return new BentWorld(raster, scale, violations, stronger);
    }

    public boolean passes() {
        return violations.isEmpty();
    }
}
