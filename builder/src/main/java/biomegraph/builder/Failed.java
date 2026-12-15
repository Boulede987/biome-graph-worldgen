package biomegraph.builder;

import java.util.List;

import biomegraph.layout.LayoutViolation;

/** The budget ran out: the validator's complaints about the best map found. */
public record Failed(List<LayoutViolation> violations, BuildStats stats) implements BuildResult {

    public Failed {
        violations = List.copyOf(violations);
        if (violations.isEmpty()) {
            throw new IllegalArgumentException("a failed build must name at least one broken rule");
        }
    }
}
