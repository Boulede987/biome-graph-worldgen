package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
import biomegraph.io.LibraryWorld;
import biomegraph.io.LibraryWorlds;
import biomegraph.io.LibraryWorldsReport;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.RuleKind;
import biomegraph.tier1.HexGraph;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Tier1Report;

/**
 * {@code Tier2Command <graph file> [radius] [threads] [wall seconds]}: the editor check. First the
 * graph's library worlds ({@link LibraryWorlds}): each invalid one is repaired under the edited graph
 * (2 minutes each) and replaced by its repair, or deleted and replaced by a world built at its radius.
 * One valid world means the graph ships. With no library world, one is built from an open map at the
 * given radius, or at the Tier 1 fill radius when omitted, and saved with the graph. When the graph
 * ends with no valid world, the conflict search runs with a budget as long as the build's. Exit code
 * 1 unless the graph ends with a valid library world.
 */
public final class Tier2Command {

    private static final int DEFAULT_THREADS = 6;
    private static final int MAX_VIOLATIONS_SHOWN = 20;
    private static final double DEFAULT_WALL_SECONDS = 60;
    /** NEEDS row: each invalid library world of an edited graph is repaired within 2 minutes. */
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
        int radius = arguments.length > RADIUS_ARGUMENT ? positiveInt(arguments[RADIUS_ARGUMENT], "radius") : fillRadius(graph);
        double wallSeconds = arguments.length > SECONDS_ARGUMENT ? positiveSeconds(arguments[SECONDS_ARGUMENT]) : DEFAULT_WALL_SECONDS;
        HexGraph hexGraph = HexGraph.of(graph);
        LibraryWorldsReport library = LibraryWorlds.check(hexGraph, graphFile);
        printLibrary(library);
        boolean noLibraryWorld = library.worlds().isEmpty();
        if (library.validCount() < library.worlds().size()) {
            library = repairOrReplaceInvalid(hexGraph, graphFile, library, new BuildBudget(threads, wallSeconds));
        }
        if (library.shippable() || (noLibraryWorld && buildWorld(hexGraph, graphFile, radius, threads, wallSeconds))) {
            System.out.println("SHIPPABLE");
            return WITNESS_EXIT_CODE;
        }
        System.out.println("NOT SHIPPABLE: no valid world under this graph");
        // The conflict search gets a budget as long as the builder's, in both CP-SAT units.
        SolverSettings conflictBudget = new SolverSettings(threads, CONFLICT_SEED, wallSeconds, wallSeconds);
        System.out.println(describe(new ConflictSearch().search(hexGraph, radius, conflictBudget)));
        return NO_WITNESS_EXIT_CODE;
    }

    private static void printLibrary(LibraryWorldsReport library) {
        System.out.println("Library worlds in " + library.folder() + ": " + library.validCount() + " of " + library.worlds().size() + " valid");
        for (LibraryWorld world : library.worlds()) {
            System.out.println(RULE_INDENT + world.file().getFileName() + ": " + state(world));
        }
    }

    /** A deleted biome hides the other rules, so it is named instead of counted. */
    private static String state(LibraryWorld world) {
        if (world.valid()) {
            return "valid";
        }
        List<String> deleted = world.violations().stream().filter(violation -> violation.rule() == RuleKind.DELETED_BIOME)
            .map(violation -> violation.biome() + " " + violation.detail()).toList();
        return deleted.isEmpty() ? world.violations().size() + " broken rules" : "uses deleted biomes: " + String.join(", ", deleted);
    }

    /** Threads and wall seconds for building a world from an open map. */
    private record BuildBudget(int threads, double wallSeconds) {
    }

    /**
     * Every invalid library world is repaired from itself and its repair takes its file's place. A world
     * the repair cannot fix is deleted and a world of its radius is built from an open map instead,
     * so later checks do not pay for it again and the folder holds worlds for this graph only.
     * Returns the folder rechecked.
     */
    private static LibraryWorldsReport repairOrReplaceInvalid(HexGraph graph, Path graphFile, LibraryWorldsReport library, BuildBudget budget) throws IOException {
        SearchSettings settings = new SearchSettings(budget.threads(), REPAIR_WALL_SECONDS, BuildSettings.EDIT_REPAIR);
        for (LibraryWorld world : library.worlds()) {
            if (!world.valid() && !repaired(graph, graphFile, world, settings)) {
                Files.delete(world.file());
                System.out.println("deleted " + world.file().getFileName() + "; building a world of radius " + world.layout().radius() + " in its place");
                buildWorld(graph, graphFile, world.layout().radius(), budget.threads(), budget.wallSeconds());
            }
        }
        LibraryWorldsReport rechecked = LibraryWorlds.check(graph, graphFile);
        System.out.println("After repair: " + rechecked.validCount() + " of " + rechecked.worlds().size() + " library worlds valid");
        return rechecked;
    }

    /** True when the world was repaired and its repair saved in its place. */
    private static boolean repaired(HexGraph graph, Path graphFile, LibraryWorld world, SearchSettings settings) throws IOException {
        if (world.layout().biomeByCell().stream().noneMatch(graph::contains)) {
            System.out.println("No repair of " + world.file().getFileName() + ": it uses only biomes deleted from the graph");
            return false;
        }
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().repair(graph, List.of(world.layout()), settings);
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        switch (outcome) {
            case Witness witness -> {
                Path replacement = LibraryWorlds.replace(world.file(), witness.layout(), graphFile);
                System.out.printf(Locale.ROOT, "Repaired %s with seed %d in %.1f s: saved to %s in its place%n", world.file().getFileName(), witness.seed(),
                    seconds, replacement.getFileName());
                return true;
            }
            case NoWitness none -> {
                System.out.printf(Locale.ROOT, "No repair of %s in %.1f s (%d finished seeds)%n", world.file().getFileName(), seconds, none.seedsTried());
                printClosestViolations(none);
                return false;
            }
        }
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

    /** A found world is saved with the graph; else the closest attempt's broken rules are printed. */
    private static boolean keepOrReport(Tier2Outcome outcome, Path graphFile) throws IOException {
        switch (outcome) {
            case Witness witness -> {
                System.out.println("saved to " + LibraryWorlds.save(witness.layout(), graphFile));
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
