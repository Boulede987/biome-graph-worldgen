package biomegraph.solver;

/** The work budget ran out with no answer: the graph is not shippable. */
public record Unknown(SolveStats stats) implements Tier2Result {
}
