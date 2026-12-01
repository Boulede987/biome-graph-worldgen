package biomegraph.solver;

/** No world fits this radius even with every rule switched off: the map itself is too small. */
public record ImpossibleAtRadius(SolveStats stats) implements ConflictOutcome {
}
