package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphReader;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Tier1Report;

/**
 * {@code Tier2Command <graph file> [radius] [workers] [deterministic budget] [wall seconds]}: Tier 2 at the given
 * radius, or at the Tier 1 fill radius when omitted. Exit code 1 unless the graph is feasible.
 */
public final class Tier2Command {

    private static final int DEFAULT_WORKERS = 6;
    private static final int RANDOM_SEED = 1;
    private static final double DEFAULT_BUDGET = 600.0;
    private static final double DEFAULT_WALL_SECONDS = 900.0;
    private static final int NOT_SHIPPABLE_EXIT_CODE = 1;

    private Tier2Command() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 1) {
            throw new IllegalArgumentException("usage: Tier2Command <graph file> [radius] [workers] [deterministic budget] [wall seconds]");
        }
        BiomeGraph graph = GraphReader.read(Path.of(arguments[0]));
        int radius = arguments.length > 1 ? Integer.parseInt(arguments[1]) : fillRadius(graph);
        int workers = arguments.length > 2 ? Integer.parseInt(arguments[2]) : DEFAULT_WORKERS;
        double budget = arguments.length > 3 ? Double.parseDouble(arguments[3]) : DEFAULT_BUDGET;
        double wallSeconds = arguments.length > 4 ? Double.parseDouble(arguments[4]) : DEFAULT_WALL_SECONDS;
        Tier2Result result = new Tier2Checker().check(graph, radius, new SolverSettings(workers, RANDOM_SEED, budget, wallSeconds));
        System.out.println("Tier 2 at radius " + radius + ", " + workers + " workers, budget " + budget + ": " + describe(result));
        if (!(result instanceof Feasible)) {
            System.exit(NOT_SHIPPABLE_EXIT_CODE);
        }
    }

    private static int fillRadius(BiomeGraph graph) {
        Tier1Report report = StaticChecker.standard().run(graph);
        if (!report.passes()) {
            throw new IllegalStateException("Tier 1 fails, so Tier 2 has no radius to check: " + report);
        }
        return report.fillRadius().getAsInt();
    }

    static String describe(Tier2Result result) {
        SolveStats stats = result.stats();
        String cost = String.format(Locale.ROOT, "%.1f s wall, %.1f deterministic, %d solves, %d cuts, %d variables, %d constraints",
            stats.wallSeconds(), stats.deterministicTime(), stats.solves(), stats.cuts(), stats.variables(), stats.constraints());
        return switch (result) {
            case Feasible feasible -> "FEASIBLE (" + cost + ") layout " + LayoutHash.of(feasible.layout());
            case Infeasible infeasible -> "INFEASIBLE (" + cost + ") conflict " + infeasible.conflict();
            case Unknown unknown -> "UNKNOWN, budget exhausted (" + cost + ")";
        };
    }
}
