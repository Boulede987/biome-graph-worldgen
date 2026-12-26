package biomegraph.warp;

import java.util.List;

/**
 * A world's map shaped at one scale of the bend and jitter, and what that broke; usable only when
 * nothing. {@code strongerScalesRejected} says why each stronger scale tried first was not used.
 */
public record BentWorld(BentMap map, double scale, List<BendViolation> violations, List<String> strongerScalesRejected) {

    public BentWorld {
        violations = List.copyOf(violations);
        strongerScalesRejected = List.copyOf(strongerScalesRejected);
    }

    BentWorld afterRejecting(List<String> stronger) {
        return new BentWorld(map, scale, violations, stronger);
    }

    public boolean passes() {
        return violations.isEmpty();
    }
}
