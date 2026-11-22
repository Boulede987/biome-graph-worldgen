package biomegraph.solver;

/** A world exists; the layout is the proof. */
public record Feasible(WorldLayout layout, SolveStats stats) implements Tier2Result {
}
