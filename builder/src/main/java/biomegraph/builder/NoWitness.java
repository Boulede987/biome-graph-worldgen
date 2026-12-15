package biomegraph.builder;

import java.util.List;

import biomegraph.layout.LayoutViolation;

/**
 * No seed built a valid world before the wall-clock cap: UNKNOWN, not proof that none exists. The
 * violations are those of the failed seed with the fewest (lowest seed on ties).
 */
public record NoWitness(long seedsTried, List<LayoutViolation> closestViolations) implements Tier2Outcome {

    public NoWitness {
        closestViolations = List.copyOf(closestViolations);
    }
}
