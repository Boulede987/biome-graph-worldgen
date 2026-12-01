package biomegraph.solver;

import java.util.List;
import java.util.SortedSet;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;

import biomegraph.tier1.HexGraph;

/** Builds and solves one relaxation per call; the time charged includes building the model. */
final class RelaxationSolver implements RuleSetSolver {

    private static final int ASSUMPTION_WORKERS = 1;
    private static final int ONE_SOLVE = 1;
    private static final double NANOS_PER_SECOND = 1e9;

    private final HexGraph graph;
    private final int radius;
    private final RuleCatalog catalog;

    /** Outcome of the assumption pass: the core's rules when infeasible, otherwise empty. */
    record CoreResult(CpSolverStatus status, List<RuleSwitch> core, SolveStats stats) {
    }

    RelaxationSolver(HexGraph graph, int radius, RuleCatalog catalog) {
        this.graph = graph;
        this.radius = radius;
        this.catalog = catalog;
    }

    @Override
    public SolveResult solve(SortedSet<RuleSwitch> kept, SolverSettings settings) {
        long start = System.nanoTime();
        RelaxationModel relaxation = RelaxationModel.of(graph, radius, catalog);
        relaxation.fixRules(kept);
        CpSolver solver = configured(settings);
        CpSolverStatus status = requireValid(solver.solve(relaxation.model()), relaxation);
        return new SolveResult(status, stats(solver, start));
    }

    /** Every rule an assumption; CP-SAT allows one worker with assumptions. */
    CoreResult core(SolverSettings settings) {
        long start = System.nanoTime();
        RelaxationModel relaxation = RelaxationModel.of(graph, radius, catalog);
        relaxation.assumeAllRules();
        CpSolver solver = configured(settings.withWorkers(ASSUMPTION_WORKERS));
        CpSolverStatus status = requireValid(solver.solve(relaxation.model()), relaxation);
        List<RuleSwitch> core = status == CpSolverStatus.INFEASIBLE ? relaxation.rulesOf(solver.sufficientAssumptionsForInfeasibility()) : List.of();
        return new CoreResult(status, core, stats(solver, start));
    }

    private static CpSolver configured(SolverSettings settings) {
        CpSolver solver = new CpSolver();
        solver.getParameters()
            .setNumWorkers(settings.workers())
            .setRandomSeed(settings.randomSeed())
            .setMaxDeterministicTime(settings.maxDeterministicTime())
            .setMaxTimeInSeconds(settings.maxWallSeconds());
        return solver;
    }

    private static CpSolverStatus requireValid(CpSolverStatus status, RelaxationModel relaxation) {
        if (status == CpSolverStatus.MODEL_INVALID || status == CpSolverStatus.UNRECOGNIZED) {
            throw new IllegalStateException("CP-SAT rejected the relaxation (" + status + "): " + relaxation.model().validate());
        }
        return status;
    }

    private static SolveStats stats(CpSolver solver, long start) {
        return new SolveStats((System.nanoTime() - start) / NANOS_PER_SECOND, solver.response().getDeterministicTime(), ONE_SOLVE);
    }
}
