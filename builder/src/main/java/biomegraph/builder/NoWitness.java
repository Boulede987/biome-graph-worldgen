package biomegraph.builder;

import java.util.List;

/**
 * No seed built a valid world before the wall-clock cap: UNKNOWN, not proof that none exists. The
 * holes are those of the failed seed that left the fewest unclaimed cells (lowest seed on ties).
 */
public record NoWitness(long seedsTried, List<Hole> fewestUnclaimedHoles) implements Tier2Outcome {

    public NoWitness {
        fewestUnclaimedHoles = List.copyOf(fewestUnclaimedHoles);
    }
}
