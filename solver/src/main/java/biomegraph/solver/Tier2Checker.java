package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Tier 2: proves a world exists, proves none does (with a conflict), or reports the budget ran out. */
public final class Tier2Checker {

    public Tier2Result check(BiomeGraph graph, int radius, SolverSettings settings) {
        ModelContext context = FeasibilityModel.build(HexGraph.of(graph), HexLattice.of(radius), FeasibilityModel.STANDARD);
        return solve(context, settings);
    }

    /**
     * Solve, check lazy rules on the solution, add cuts for what they reject, and solve again until a
     * solution passes or the budget runs out. CP-SAT runs one sequential worker whenever assumptions
     * are present, so these rounds enforce every rule on a copy without assumptions; only a proven
     * INFEASIBLE pays for the sequential pass that names the conflicting rules. Cuts are valid for
     * every layout, so INFEASIBLE with some cuts means INFEASIBLE with all.
     */
    public static Tier2Result solve(ModelContext context, SolverSettings settings) {
        OrTools.ensureLoaded();
        SolveStats used = SolveStats.NONE;
        Optional<WorldLayout> hint = Optional.empty();
        while (!settings.exhaustedBy(used)) {
            CpSolver solver = newSolver(settings.remainingAfter(used), true);
            CpModel enforced = enforcedCopy(context, hint);
            CpSolverStatus status = solver.solve(enforced);
            switch (status) {
                case OPTIMAL, FEASIBLE -> { }
                case INFEASIBLE -> {
                    return explain(context, settings, used.plus(stats(context, solver, 0)));
                }
                case UNKNOWN -> {
                    return new Unknown(used.plus(stats(context, solver, 0)));
                }
                default -> throw new IllegalStateException("CP-SAT rejected the model (" + status + "): " + enforced.validate());
            }
            WorldLayout layout = layout(context, solver);
            int cuts = addLazyCuts(context, layout);
            used = used.plus(stats(context, solver, cuts));
            if (cuts == 0) {
                return new Feasible(layout, used);
            }
            hint = Optional.of(layout);
        }
        return new Unknown(used);
    }

    /** Every rule switched on; the previous solution as a hint so the next round starts near it. */
    private static CpModel enforcedCopy(ModelContext context, Optional<WorldLayout> hint) {
        CpModel enforced = context.model().getClone();
        enforced.addBoolAnd(context.switches().all());
        hint.ifPresent(layout -> addHint(enforced, context.cells(), layout));
        return enforced;
    }

    private static void addHint(CpModel model, CellAssignment cells, WorldLayout layout) {
        for (int cell = 0; cell < cells.cellCount(); cell++) {
            int chosen = cells.indexOf(layout.biomeByCell().get(cell));
            for (int biome = 0; biome < cells.biomeCount(); biome++) {
                if (cells.allows(cell, biome)) {
                    model.addHint(cells.literal(cell, biome), biome == chosen);
                }
            }
        }
    }

    private static int addLazyCuts(ModelContext context, WorldLayout layout) {
        return context.lazyRules().stream().mapToInt(rule -> rule.addCuts(context, layout)).sum();
    }

    /** Conflict pass with assumptions over the model and every cut so far; its cost is added to the rounds. */
    private static Infeasible explain(ModelContext context, SolverSettings settings, SolveStats rounds) {
        context.model().addAssumptions(context.switches().all());
        CpSolver solver = newSolver(settings, true);
        CpSolverStatus status = solver.solve(context.model());
        SolveStats total = rounds.plus(stats(context, solver, 0));
        if (status != CpSolverStatus.INFEASIBLE) {
            throw new IllegalStateException("Tier 2 proved the graph infeasible, but the conflict pass ended " + status
                + " within the budget, so no rule can be named (" + total + ")");
        }
        return new Infeasible(context.switches().rulesOf(conflictIndices(context, settings, solver)), total);
    }

    private static SolveStats stats(ModelContext context, CpSolver solver, int cuts) {
        return new SolveStats(solver.wallTime(), solver.response().getDeterministicTime(),
            context.model().model().getVariablesCount(), context.model().model().getConstraintsCount(), 1, cuts);
    }

    private static CpSolver newSolver(SolverSettings settings, boolean presolve) {
        CpSolver solver = new CpSolver();
        solver.getParameters()
            .setNumWorkers(settings.workers())
            .setRandomSeed(settings.randomSeed())
            .setMaxDeterministicTime(settings.maxDeterministicTime())
            .setMaxTimeInSeconds(settings.maxWallSeconds())
            .setCpModelPresolve(presolve);
        return solver;
    }

    /** Presolve can prove infeasibility without naming assumptions; a second solve without it recovers them. */
    private static List<Integer> conflictIndices(ModelContext context, SolverSettings settings, CpSolver solver) {
        List<Integer> core = solver.sufficientAssumptionsForInfeasibility();
        if (!core.isEmpty()) {
            return core;
        }
        CpSolver withoutPresolve = newSolver(settings, false);
        return withoutPresolve.solve(context.model()) == CpSolverStatus.INFEASIBLE ? withoutPresolve.sufficientAssumptionsForInfeasibility() : core;
    }

    private static WorldLayout layout(ModelContext context, CpSolver solver) {
        List<BiomeId> biomeByCell = new ArrayList<>();
        for (int cell = 0; cell < context.cells().cellCount(); cell++) {
            biomeByCell.add(biomeAt(context.cells(), solver, cell));
        }
        return new WorldLayout(context.lattice().radius(), biomeByCell);
    }

    private static BiomeId biomeAt(CellAssignment cells, CpSolver solver, int cell) {
        for (int biome = 0; biome < cells.biomeCount(); biome++) {
            if (cells.allows(cell, biome) && solver.booleanValue(cells.literal(cell, biome))) {
                return cells.biome(biome);
            }
        }
        throw new IllegalStateException("solved layout leaves cell " + cell + " without a biome");
    }
}
