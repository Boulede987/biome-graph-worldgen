package biomegraph.solver;

/** The relaxation proved nothing: it has a solution, or the budget ran out before an answer. */
public record NoProof(NoProofReason reason, SolveStats stats) implements ConflictOutcome {
}
