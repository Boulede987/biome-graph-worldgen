package biomegraph.solver;

import java.util.SortedSet;

import com.google.ortools.sat.CpSolverStatus;

/** Solves the relaxation with only the kept rules on. */
interface RuleSetSolver {

    SolveResult solve(SortedSet<RuleSwitch> kept, SolverSettings settings);

    record SolveResult(CpSolverStatus status, SolveStats stats) {
    }
}
