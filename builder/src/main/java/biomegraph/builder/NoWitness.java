package biomegraph.builder;

/** No seed built a valid world before the wall-clock cap: UNKNOWN, not proof that none exists. */
public record NoWitness(long seedsTried) implements Tier2Outcome {
}
