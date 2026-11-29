package biomegraph.builder;

import biomegraph.layout.WorldLayout;

/** The lowest seed whose build passed the validator, and its world. */
public record Witness(long seed, WorldLayout layout) implements Tier2Outcome {
}
