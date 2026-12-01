package biomegraph.solver;

public enum NoProofReason {
    /** The relaxation has a solution; the graph may still be impossible. */
    FEASIBLE,
    /** The budget ran out before CP-SAT answered. */
    UNKNOWN
}
