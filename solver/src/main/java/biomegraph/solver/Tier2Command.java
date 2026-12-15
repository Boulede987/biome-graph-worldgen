package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Collectors;

import biomegraph.builder.BuildSettings;
import biomegraph.builder.NoWitness;
import biomegraph.builder.SearchSettings;
import biomegraph.builder.Tier2Outcome;
import biomegraph.builder.Tier2Search;
import biomegraph.builder.Witness;
import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphReader;
import biomegraph.io.SavedWorld;
import biomegraph.io.SavedWorlds;
import biomegraph.io.SavedWorldsReport;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Tier1Report;

/**
 * {@code Tier2Command <graph file> [radius] [threads] [wall seconds]}: the editor check. First the
 * graph's saved worlds ({@link SavedWorlds}): one still valid means the graph ships. Else they are
 * repaired under the edited graph (2 minutes); else a world is built from an open map at the given
 * radius, or at the Tier 1 fill radius when omitted. A repaired or built world is saved with the
 * graph. When none is found, the conflict search runs with a budget as long as the build's. Exit
 * code 1 unless the graph ends with a valid saved world.
 */
public final class Tier2Command {

    private static final int DEFAULT_THREADS = 6;
    private static final int MAX_VIOLATIONS_SHOWN = 20;
    private static final double DEFAULT_WALL_SECONDS = 60;
    /** NEEDS row: an edited graph is repaired from its saved worlds within 2 minutes. */
    private static final double REPAIR_WALL_SECONDS = 120;
    private static final int WITNESS_EXIT_CODE = 0;
    private static final int NO_WITNESS_EXIT_CODE = 1;
    private static final int CONFLICT_SEED = 0;
    private static final double NANOS_PER_SECOND = 1e9;
    private static final String RULE_INDENT = "  ";
    private static final String RULE_SEPARATOR = System.lineSeparator() + RULE_INDENT;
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
        Path graphFile = Path.of(arguments[GRAPH_ARGUMENT]);
        BiomeGraph graph = GraphReader.read(graphFile);
        int threads = arguments.length > THREADS_ARGUMENT ? positiveInt(arguments[THREADS_ARGUMENT], "threads") : DEFAULT_THREADS;
        HexGraph hexGraph = HexGraph.of(graph);
        SavedWorldsReport saved = SavedWorlds.check(hexGraph, graphFile);
        printSaved(saved);
        if (saved.shippable()) {
            return WITNESS_EXIT_CODE;
        }
        if (!saved.worlds().isEmpty() && repairSaved(hexGraph, graphFile, saved, threads)) {
            return WITNESS_EXIT_CODE;
        }
        int radius = arguments.length > RADIUS_ARGUMENT ? positiveInt(arguments[RADIUS_ARGUMENT], "radius") : fillRadius(graph);
        double wallSeconds = arguments.length > SECONDS_ARGUMENT ? positiveSeconds(arguments[SECONDS_ARGUMENT]) : DEFAULT_WALL_SECONDS;
        if (buildWorld(hexGraph, graphFile, radius, threads, wallSeconds)) {
            return WITNESS_EXIT_CODE;
        }
        // The conflict search gets a budget as long as the builder's, in both CP-SAT units.
        SolverSettings conflictBudget = new SolverSettings(threads, CONFLICT_SEED, wallSeconds, wallSeconds);
        System.out.println(describe(new ConflictSearch().search(hexGraph, radius, conflictBudget)));
        return NO_WITNESS_EXIT_CODE;
    }

    private static void printSaved(SavedWorldsReport saved) {
        System.out.println("Saved worlds in " + saved.folder() + ": " + saved.validCount() + " of " + saved.worlds().size() + " valid");
        for (SavedWorld world : saved.worlds()) {
            String state = world.valid() ? "valid" : world.violations().size() + " broken rules";
            System.out.println(RULE_INDENT + world.file().getFileName() + ": " + state);
        }
        System.out.println(saved.shippable() ? "SHIPPABLE" : "NOT SHIPPABLE: no saved world is valid under this graph");
    }

    /** Seed s repairs saved world s modulo their count. */
    private static boolean repairSaved(HexGraph graph, Path graphFile, SavedWorldsReport saved, int threads) throws IOException {
        long start = System.nanoTime();
        SearchSettings settings = new SearchSettings(threads, REPAIR_WALL_SECONDS, BuildSettings.EDIT_REPAIR);
        Tier2Outcome outcome = new Tier2Search().repair(graph, saved.layouts(), settings);
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        String verdict = switch (outcome) {
            case Witness witness -> "REPAIRED " + saved.worlds().get(Tier2Search.startIndex(saved.worlds().size(), witness.seed())).file().getFileName()
                + " with seed " + witness.seed();
            case NoWitness none -> "no repair in " + none.seedsTried() + " finished seeds";
        };
        System.out.printf(Locale.ROOT, "Repair of %d saved worlds, %d threads, %.1f s: %s%n", saved.worlds().size(), threads, seconds, verdict);
        return keepOrReport(outcome, graphFile);
    }

    private static boolean buildWorld(HexGraph graph, Path graphFile, int radius, int threads, double wallSeconds) throws IOException {
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().search(graph, radius, new SearchSettings(threads, wallSeconds, BuildSettings.EDITOR_CHECK));
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        String verdict = switch (outcome) {
            case Witness witness -> "WORLD FOUND, seed " + witness.seed() + ", layout " + LayoutHash.of(witness.layout());
            case NoWitness none -> "builder: no world in " + none.seedsTried() + " finished seeds";
        };
        System.out.printf(Locale.ROOT, "Tier 2 at radius %d, %d threads, %.1f s: %s%n", radius, threads, seconds, verdict);
        return keepOrReport(outcome, graphFile);
    }

    /** A found world is saved with the graph, which then ships; else the closest attempt's broken rules are printed. */
    private static boolean keepOrReport(Tier2Outcome outcome, Path graphFile) throws IOException {
        switch (outcome) {
            case Witness witness -> {
                System.out.println("saved to " + SavedWorlds.save(witness.layout(), graphFile) + "; the graph ships");
                return true;
            }
            case NoWitness none -> {
                printClosestViolations(none);
                return false;
            }
        }
    }

    private static void printClosestViolations(NoWitness none) {
        System.out.println("closest attempt, " + none.closestViolations().size() + " broken rules:");
        none.closestViolations().stream().limit(MAX_VIOLATIONS_SHOWN).forEach(violation -> System.out.println(RULE_INDENT + violation));
    }

    private static int positiveInt(String text, String name) {
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException notNumber) {
            throw new IllegalArgumentException(name + " must be a whole number, got '" + text + "'; " + USAGE, notNumber);
        }
        if (value < 1) {
            throw new IllegalArgumentException(name + " must be >= 1, got " + value + "; " + USAGE);
        }
        return value;
    }

    private static double positiveSeconds(String text) {
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException notNumber) {
            throw new IllegalArgumentException("wall seconds must be a number, got '" + text + "'; " + USAGE, notNumber);
        }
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
