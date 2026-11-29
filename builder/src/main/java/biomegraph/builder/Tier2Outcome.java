package biomegraph.builder;

/** Tier 2 search result: a witness world, or none found before the cap (UNKNOWN). */
public sealed interface Tier2Outcome permits Witness, NoWitness {
}
