package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphReader;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Tier1Report;

/**
 * {@code Tier2Command <graph file> [radius] [threads] [wall seconds]}: the editor check at the given
 * radius, or at the Tier 1 fill radius when omitted. Exit code 1 unless a witness world is found.
 */
public final class Tier2Command {

    private static final int DEFAULT_THREADS = 6;
    private static final double DEFAULT_WALL_SECONDS = 60;
    private static final int NO_WITNESS_EXIT_CODE = 1;

    private Tier2Command() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 1) {
            throw new IllegalArgumentException("usage: Tier2Command <graph file> [radius] [threads] [wall seconds]");
        }
        BiomeGraph graph = GraphReader.read(Path.of(arguments[0]));
        int radius = arguments.length > 1 ? Integer.parseInt(arguments[1]) : fillRadius(graph);
        int threads = arguments.length > 2 ? Integer.parseInt(arguments[2]) : DEFAULT_THREADS;
        double wallSeconds = arguments.length > 3 ? Double.parseDouble(arguments[3]) : DEFAULT_WALL_SECONDS;
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().search(HexGraph.of(graph), radius, new SearchSettings(threads, wallSeconds, BuildSettings.EDITOR_CHECK));
        double seconds = (System.nanoTime() - start) / 1e9;
        String verdict = switch (outcome) {
            case Witness witness -> "WORLD FOUND, seed " + witness.seed() + ", layout " + LayoutHash.of(witness.layout());
            case NoWitness none -> "UNKNOWN, no world in " + none.seedsTried() + " seeds";
        };
        System.out.printf(Locale.ROOT, "Tier 2 at radius %d, %d threads, %.1f s: %s%n", radius, threads, seconds, verdict);
        if (outcome instanceof NoWitness) {
            System.exit(NO_WITNESS_EXIT_CODE);
        }
    }

    private static int fillRadius(BiomeGraph graph) {
        Tier1Report report = StaticChecker.standard().run(graph);
        if (!report.passes()) {
            throw new IllegalStateException("Tier 1 fails, so Tier 2 has no radius to check: " + report);
        }
        return report.fillRadius().getAsInt();
    }
}
