package biomegraph.builder;

import java.util.List;

import biomegraph.layout.LayoutViolation;

/** The budget ran out: the holes left unclaimed, or the validator's complaints about the finished map. */
public record Failed(List<Hole> holes, List<LayoutViolation> violations, BuildStats stats) implements BuildResult {

    public Failed {
        holes = List.copyOf(holes);
        violations = List.copyOf(violations);
    }

    public int unclaimedCells() {
        return holes.stream().mapToInt(Hole::size).sum();
    }
}
