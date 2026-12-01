package biomegraph.solver;

import java.util.List;

/**
 * These rules together make the graph impossible at the radius: proven, not suspected. Minimal when
 * every rule was shown necessary; otherwise the budget ran out first and some rule may be spare.
 */
public record Conflict(List<RuleSwitch> rules, boolean minimal, SolveStats stats) implements ConflictOutcome {

    public Conflict {
        rules = List.copyOf(rules);
        if (rules.isEmpty()) {
            throw new IllegalArgumentException("a conflict names at least one rule");
        }
    }

    /** Proven infeasible with these rules, but no budget left to shrink them. */
    static Conflict unshrunk(List<RuleSwitch> rules, SolveStats stats) {
        return new Conflict(rules, false, stats);
    }
}
