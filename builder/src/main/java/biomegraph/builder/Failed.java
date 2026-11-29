package biomegraph.builder;

import java.util.List;

import biomegraph.layout.LayoutViolation;

/** The budget ran out: cells still unclaimed, or the validator's complaints about the finished map. */
public record Failed(int unclaimedCells, List<LayoutViolation> violations, BuildStats stats) implements BuildResult {

    public Failed {
        violations = List.copyOf(violations);
    }
}
