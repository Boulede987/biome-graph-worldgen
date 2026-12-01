package biomegraph.solver;

import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import com.google.ortools.sat.CpSolverStatus;

import biomegraph.tier1.HexGraph;

/**
 * Every rule on first, on all workers; only a proven conflict pays for the one-worker assumption
 * pass and the shrinking. All steps share one budget.
 */
public final class ConflictSearch {

    private static final SortedSet<RuleSwitch> NO_RULES = new TreeSet<>();

    public ConflictOutcome search(HexGraph graph, int radius, SolverSettings settings) {
        RuleCatalog catalog = RuleCatalog.of(graph);
        RelaxationSolver solver = new RelaxationSolver(graph, radius, catalog);
        RuleSetSolver.SolveResult allRulesOn = solver.solve(catalog.rules(), settings);
        return switch (allRulesOn.status()) {
            case OPTIMAL, FEASIBLE -> new NoProof(NoProofReason.FEASIBLE, allRulesOn.stats());
            case UNKNOWN -> new NoProof(NoProofReason.UNKNOWN, allRulesOn.stats());
            case INFEASIBLE -> explain(solver, catalog, settings, allRulesOn.stats());
            default -> throw new IllegalStateException("unexpected CP-SAT status " + allRulesOn.status() + " with every rule on");
        };
    }

    /** Infeasible with every rule on: is it the map alone, and if not, which rules. */
    private static ConflictOutcome explain(RelaxationSolver solver, RuleCatalog catalog, SolverSettings settings, SolveStats used) {
        if (settings.exhaustedBy(used)) {
            return Conflict.unshrunk(List.copyOf(catalog.rules()), used);
        }
        RuleSetSolver.SolveResult allRulesOff = solver.solve(NO_RULES, settings.remainingAfter(used));
        SolveStats afterRulesOff = used.plus(allRulesOff.stats());
        if (allRulesOff.status() == CpSolverStatus.INFEASIBLE) {
            return new ImpossibleAtRadius(afterRulesOff);
        }
        return nameRules(solver, catalog, settings, afterRulesOff);
    }

    /** Core by assumptions, then shrink; without a core in budget, every rule is reported unshrunk. */
    private static ConflictOutcome nameRules(RelaxationSolver solver, RuleCatalog catalog, SolverSettings settings, SolveStats used) {
        if (settings.exhaustedBy(used)) {
            return Conflict.unshrunk(List.copyOf(catalog.rules()), used);
        }
        RelaxationSolver.CoreResult core = solver.core(settings.remainingAfter(used));
        SolveStats afterCore = used.plus(core.stats());
        if (core.status() == CpSolverStatus.UNKNOWN) {
            return Conflict.unshrunk(List.copyOf(catalog.rules()), afterCore);
        }
        requireCore(core);
        return new CoreShrinker(solver).shrink(core.core(), settings, afterCore);
    }

    private static void requireCore(RelaxationSolver.CoreResult core) {
        if (core.status() != CpSolverStatus.INFEASIBLE) {
            throw new IllegalStateException("with every rule on the relaxation is infeasible, but the core pass ended " + core.status());
        }
        if (core.core().isEmpty()) {
            throw new IllegalStateException("the relaxation is feasible with every rule off, yet CP-SAT named no rule in the core");
        }
    }
}
