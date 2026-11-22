package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphReader;

/**
 * {@code ScaleProbeCommand <graph file> [deterministic budget]}: times Tier 2 at R = 23, 26, 30 with
 * 1 worker (generation setting) and 6 workers (editing setting, the CPU cap). Measurement only.
 */
public final class ScaleProbeCommand {

    private static final List<Integer> RADII = List.of(23, 26, 30);
    private static final List<Integer> WORKER_COUNTS = List.of(1, 6);
    private static final int RANDOM_SEED = 1;
    private static final double DEFAULT_BUDGET = 600.0;
    private static final double WALL_SECONDS_PER_SOLVE = 900.0;

    private ScaleProbeCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 1) {
            throw new IllegalArgumentException("usage: ScaleProbeCommand <graph file> [deterministic budget]");
        }
        BiomeGraph graph = GraphReader.read(Path.of(arguments[0]));
        double budget = arguments.length > 1 ? Double.parseDouble(arguments[1]) : DEFAULT_BUDGET;
        System.out.println("Scale probe: " + graph + ", budget " + budget + " deterministic per solve");
        for (int radius : RADII) {
            probeRadius(graph, radius, budget);
        }
    }

    private static void probeRadius(BiomeGraph graph, int radius, double budget) {
        for (int workers : WORKER_COUNTS) {
            long buildStart = System.nanoTime();
            Tier2Result result = new Tier2Checker().check(graph, radius, new SolverSettings(workers, RANDOM_SEED, budget, WALL_SECONDS_PER_SOLVE));
            double totalSeconds = (System.nanoTime() - buildStart) / 1e9;
            System.out.printf("R=%d workers=%d total %.1f s (build + solve): %s%n", radius, workers, totalSeconds, Tier2Command.describe(result));
        }
    }
}
