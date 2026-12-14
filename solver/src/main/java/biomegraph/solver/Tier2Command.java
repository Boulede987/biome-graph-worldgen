package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Collectors;

import biomegraph.builder.BuildSettings;
import biomegraph.builder.HoleReport;
import biomegraph.builder.NoWitness;
import biomegraph.builder.SearchSettings;
import biomegraph.builder.Tier2Outcome;
import biomegraph.builder.Tier2Search;
import biomegraph.builder.Witness;
import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphReader;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Tier1Report;

/**
 * {@code Tier2Command <graph file> [radius] [threads] [wall seconds]}: the editor check at the given
 * radius, or at the Tier 1 fill radius when omitted. When the builder finds no world, the conflict
 * search runs with its own budget of the same length. Exit code 1 unless a witness world is found.
 */
public final class Tier2Command {

    private static final int DEFAULT_THREADS = 6;
    private static final double DEFAULT_WALL_SECONDS = 60;
    private static final int WITNESS_EXIT_CODE = 0;
    private static final int NO_WITNESS_EXIT_CODE = 1;
    private static final int CONFLICT_SEED = 0;
    private static final double NANOS_PER_SECOND = 1e9;
    private static final String RULE_SEPARATOR = System.lineSeparator() + "  ";
    private static final String USAGE = "usage: Tier2Command <graph file> [radius] [threads] [wall seconds]";
    private static final int GRAPH_ARGUMENT = 0;
    private static final int RADIUS_ARGUMENT = 1;
    private static final int THREADS_ARGUMENT = 2;
    private static final int SECONDS_ARGUMENT = 3;

    private Tier2Command() {
    }

    public static void main(String[] arguments) throws IOException {
        System.exit(run(arguments));
    }

    static int run(String[] arguments) throws IOException {
        if (arguments.length <= GRAPH_ARGUMENT) {
            throw new IllegalArgumentException(USAGE);
        }
        BiomeGraph graph = GraphReader.read(Path.of(arguments[GRAPH_ARGUMENT]));
        int radius = arguments.length > RADIUS_ARGUMENT ? positiveInt(arguments[RADIUS_ARGUMENT], "radius") : fillRadius(graph);
        int threads = arguments.length > THREADS_ARGUMENT ? positiveInt(arguments[THREADS_ARGUMENT], "threads") : DEFAULT_THREADS;
        double wallSeconds = arguments.length > SECONDS_ARGUMENT ? positiveSeconds(arguments[SECONDS_ARGUMENT]) : DEFAULT_WALL_SECONDS;
        Tier2Outcome outcome = searchWorld(graph, radius, threads, wallSeconds);
        if (outcome instanceof Witness) {
            return WITNESS_EXIT_CODE;
        }
        // The conflict search gets a budget as long as the builder's, in both CP-SAT units.
        SolverSettings conflictBudget = new SolverSettings(threads, CONFLICT_SEED, wallSeconds, wallSeconds);
        System.out.println(describe(new ConflictSearch().search(HexGraph.of(graph), radius, conflictBudget)));
        return NO_WITNESS_EXIT_CODE;
    }

    private static Tier2Outcome searchWorld(BiomeGraph graph, int radius, int threads, double wallSeconds) {
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().search(HexGraph.of(graph), radius, new SearchSettings(threads, wallSeconds, BuildSettings.EDITOR_CHECK));
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        String verdict = switch (outcome) {
            case Witness witness -> "WORLD FOUND, seed " + witness.seed() + ", layout " + LayoutHash.of(witness.layout());
            case NoWitness none -> "builder: no world in " + none.seedsTried() + " seeds";
        };
        System.out.printf(Locale.ROOT, "Tier 2 at radius %d, %d threads, %.1f s: %s%n", radius, threads, seconds, verdict);
        if (outcome instanceof NoWitness none) {
            System.out.println("closest failed seed:");
            HoleReport.lines(none.fewestUnclaimedHoles()).forEach(System.out::println);
        }
        return outcome;
    }

    private static int positiveInt(String text, String name) {
        int value = Integer.parseInt(text);
        if (value < 1) {
            throw new IllegalArgumentException(name + " must be >= 1, got " + value + "; " + USAGE);
        }
        return value;
    }

    private static double positiveSeconds(String text) {
        double value = Double.parseDouble(text);
        if (!(value > 0) || !Double.isFinite(value)) {
            throw new IllegalArgumentException("wall seconds must be positive and finite, got " + text + "; " + USAGE);
        }
        return value;
    }

    private static String describe(ConflictOutcome outcome) {
        String cost = String.format(Locale.ROOT, " (%.1f s, %d solves)", outcome.stats().wallSeconds(), outcome.stats().solves());
        return switch (outcome) {
            case Conflict conflict -> (conflict.minimal() ? "impossible, minimal conflict" : "impossible, conflict (may not be minimal)")
                + cost + ":" + RULE_SEPARATOR + conflict.rules().stream().map(RuleSwitch::toString).collect(Collectors.joining(RULE_SEPARATOR));
            case ImpossibleAtRadius impossible -> "impossible at this radius whatever the rules: the map is too small" + cost;
            case NoProof noProof -> describeNoProof(noProof) + cost;
        };
    }

    private static String describeNoProof(NoProof noProof) {
        return switch (noProof.reason()) {
            case FEASIBLE -> "relaxation feasible: no proof";
            case UNKNOWN -> "relaxation undecided in budget: no proof";
        };
    }

    private static int fillRadius(BiomeGraph graph) {
        Tier1Report report = StaticChecker.standard().run(graph);
        if (!report.passes()) {
            throw new IllegalStateException("Tier 1 fails, so Tier 2 has no radius to check: " + report);
        }
        return report.fillRadius().getAsInt();
    }
}
