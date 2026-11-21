package biomegraph.tier1;

import java.util.List;
import java.util.OptionalInt;

/**
 * Tier 1 result. {@code radiusViolationsAtCap} explains a missing {@code lowerBoundRadius}; it is
 * empty when some radius passes. Passing is necessary, not sufficient: only Tier 2 proves a world exists.
 */
public record Tier1Report(List<Violation> graphViolations, OptionalInt lowerBoundRadius, List<Violation> radiusViolationsAtCap, OptionalInt fillRadius) {

    public Tier1Report {
        graphViolations = List.copyOf(graphViolations);
        radiusViolationsAtCap = List.copyOf(radiusViolationsAtCap);
    }

    public boolean passes() {
        return graphViolations.isEmpty() && lowerBoundRadius.isPresent() && fillRadius.isPresent();
    }
}
