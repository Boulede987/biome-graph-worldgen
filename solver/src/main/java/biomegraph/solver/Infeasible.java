package biomegraph.solver;

import java.util.List;

/** No world exists; {@code conflict} is a set of rules that cannot all hold (not always the smallest). */
public record Infeasible(List<RuleSwitch> conflict, SolveStats stats) implements Tier2Result {

    public Infeasible {
        conflict = List.copyOf(conflict);
    }
}
