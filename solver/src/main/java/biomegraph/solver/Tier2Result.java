package biomegraph.solver;

/** Tier 2 verdict. Only {@link Feasible} makes a graph shippable; {@link Unknown} means the budget ran out. */
public sealed interface Tier2Result permits Feasible, Infeasible, Unknown {

    SolveStats stats();
}
