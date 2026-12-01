package biomegraph.solver;

/** Result of the conflict search: rules proven to conflict, or no proof. */
public sealed interface ConflictOutcome permits Conflict, NoProof, ImpossibleAtRadius {

    SolveStats stats();
}
