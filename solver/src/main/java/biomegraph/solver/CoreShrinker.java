package biomegraph.solver;

import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import com.google.ortools.sat.CpSolverStatus;

/**
 * Deletion shrinking: drop each core rule in turn, in rule order, and keep it out when the rest still
 * conflicts. A rule whose test runs out of budget stays in, and the set is then not shown minimal.
 */
final class CoreShrinker {

    private final RuleSetSolver solver;

    CoreShrinker(RuleSetSolver solver) {
        this.solver = solver;
    }

    Conflict shrink(List<RuleSwitch> core, SolverSettings settings, SolveStats usedBefore) {
        Progress progress = new Progress(new TreeSet<>(core), usedBefore, true);
        for (RuleSwitch rule : core) {
            if (settings.exhaustedBy(progress.used())) {
                return new Conflict(List.copyOf(progress.kept()), false, progress.used());
            }
            progress = tryDropping(rule, progress, settings);
        }
        return new Conflict(List.copyOf(progress.kept()), progress.minimal(), progress.used());
    }

    private record Progress(SortedSet<RuleSwitch> kept, SolveStats used, boolean minimal) {
    }

    private Progress tryDropping(RuleSwitch rule, Progress progress, SolverSettings settings) {
        SortedSet<RuleSwitch> without = new TreeSet<>(progress.kept());
        without.remove(rule);
        RuleSetSolver.SolveResult test = solver.solve(without, settings.remainingAfter(progress.used()));
        SolveStats used = progress.used().plus(test.stats());
        return switch (test.status()) {
            case INFEASIBLE -> new Progress(without, used, progress.minimal());
            case UNKNOWN -> new Progress(progress.kept(), used, false);
            case OPTIMAL, FEASIBLE -> new Progress(progress.kept(), used, progress.minimal());
            default -> throw new IllegalStateException("CP-SAT ended " + test.status() + " while testing " + rule);
        };
    }
}
