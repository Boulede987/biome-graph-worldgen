package biomegraph.builder;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.io.GraphReader;
import biomegraph.io.LibraryWorlds;
import biomegraph.io.LibraryWorldsReport;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Measurement for the NEEDS row on edit repair: random edits of 1 to 5 changes to the current graph,
 * each repaired from all its library worlds by the editor check's repair (6 threads, 2 minutes per
 * trial). Each trial prints how many rules the edit broke in the closest library world, since an edit
 * that breaks nothing is repaired at once. Run with {@code ./gradlew :builder:editRepairProbe}; with
 * the argument {@code delete}, each trial first deletes a biome its library world uses, then makes 0 to 4
 * other random changes, and repairs from that world alone, as the editor check does.
 */
public final class EditRepairProbe {

    private static final int TRIALS = 10;
    private static final int FEWEST_CHANGES = 1;
    private static final int MOST_CHANGES = 5;
    /** The NEEDS row allows 6 of the 12 logical cores, leaving the machine usable. */
    private static final int THREADS = 6;
    private static final double WALL_SECONDS = 120;
    private static final Path GRAPH_FILE = Path.of("graphs", "biome-graph.json");
    private static final double NANOS_PER_SECOND = 1e9;
    private static final String DELETE_MODE = "delete";
    private static final int MOST_CHANGES_AFTER_DELETION = 4;

    private record Trial(int changes, int brokenRules, boolean repaired, double seconds, String outcome) {
    }

    private EditRepairProbe() {
    }

    public static void main(String[] arguments) throws Exception {
        BiomeGraph graph = GraphReader.read(GRAPH_FILE);
        LibraryWorldsReport library = LibraryWorlds.check(HexGraph.of(graph), GRAPH_FILE);
        if (!library.shippable()) {
            throw new IllegalStateException("no valid library world in " + library.folder() + " to repair from");
        }
        long start = System.nanoTime();
        int repaired = 0;
        for (int trial = 0; trial < TRIALS; trial++) {
            Trial result = runTrial(graph, library.layouts(), trial, deleting(arguments));
            repaired += result.repaired() ? 1 : 0;
            System.out.printf(Locale.ROOT, "trial %d, %d changes, %d rules broken: %s in %.1f s%n", trial, result.changes(), result.brokenRules(),
                result.outcome(), result.seconds());
        }
        System.out.printf(Locale.ROOT, "Repaired %d of %d, each within %.0f s; %.0f s in all%n", repaired, TRIALS, WALL_SECONDS,
            (System.nanoTime() - start) / NANOS_PER_SECOND);
    }

    private static boolean deleting(String[] arguments) {
        if (arguments.length > 0 && !arguments[0].equals(DELETE_MODE)) {
            throw new IllegalArgumentException("usage: EditRepairProbe [" + DELETE_MODE + "], got " + arguments[0]);
        }
        return arguments.length > 0;
    }

    private static Trial runTrial(BiomeGraph graph, List<WorldLayout> worlds, int trial, boolean deleting) {
        WorldLayout sourceWorld = worlds.get(trial % worlds.size());
        int changes = deleting ? trial % (MOST_CHANGES_AFTER_DELETION + 1) : FEWEST_CHANGES + trial % (MOST_CHANGES - FEWEST_CHANGES + 1);
        BiomeGraph beforeRandomEdits = deleting ? GraphEdits.apply(graph, sourceWorld, GraphEdits.Kind.REMOVE_BIOME, trial) : graph;
        HexGraph edited = HexGraph.of(GraphEdits.random(beforeRandomEdits, sourceWorld, changes, trial));
        List<WorldLayout> starts = deleting ? List.of(sourceWorld) : worlds;
        int brokenRules = starts.stream().mapToInt(world -> brokenAfterReplacement(edited, world)).min().orElseThrow();
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().repair(edited, starts, new SearchSettings(THREADS, WALL_SECONDS, BuildSettings.EDIT_REPAIR));
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        boolean repaired = outcome instanceof Witness && seconds <= WALL_SECONDS;
        return new Trial(changes, brokenRules, repaired, seconds, describe(outcome));
    }

    /** A deleted biome hides every other rule, so rules are counted once it is replaced, as the repair starts. */
    private static int brokenAfterReplacement(HexGraph edited, WorldLayout world) {
        return LayoutValidator.violations(edited, DeletedBiomeReplacement.replace(edited, world)).size();
    }

    private static String describe(Tier2Outcome outcome) {
        return switch (outcome) {
            case Witness witness -> "repaired by seed " + witness.seed();
            case NoWitness none -> "NOT repaired after " + none.seedsTried() + " finished seeds, broken: " + none.closestViolations();
        };
    }
}
