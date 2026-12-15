package biomegraph.builder;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.io.GraphReader;
import biomegraph.io.SavedWorlds;
import biomegraph.io.SavedWorldsReport;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Measurement for the NEEDS row on edit repair: random edits of 1 to 5 changes to the current graph,
 * each repaired from all its saved worlds by the editor check's repair (6 threads, 2 minutes per
 * trial). Each trial prints how many rules the edit broke in the closest saved world, since an edit
 * that breaks nothing is repaired at once. Run with {@code ./gradlew :builder:editRepairProbe}.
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

    private record Trial(int changes, int brokenRules, boolean repaired, double seconds, String outcome) {
    }

    private EditRepairProbe() {
    }

    public static void main(String[] arguments) throws Exception {
        BiomeGraph graph = GraphReader.read(GRAPH_FILE);
        SavedWorldsReport saved = SavedWorlds.check(HexGraph.of(graph), GRAPH_FILE);
        if (!saved.shippable()) {
            throw new IllegalStateException("no saved valid world in " + saved.folder() + " to repair from");
        }
        long start = System.nanoTime();
        int repaired = 0;
        for (int trial = 0; trial < TRIALS; trial++) {
            Trial result = runTrial(graph, saved.layouts(), trial);
            repaired += result.repaired() ? 1 : 0;
            System.out.printf(Locale.ROOT, "trial %d, %d changes, %d rules broken: %s in %.1f s%n", trial, result.changes(), result.brokenRules(),
                result.outcome(), result.seconds());
        }
        System.out.printf(Locale.ROOT, "Repaired %d of %d, each within %.0f s; %.0f s in all%n", repaired, TRIALS, WALL_SECONDS,
            (System.nanoTime() - start) / NANOS_PER_SECOND);
    }

    private static Trial runTrial(BiomeGraph graph, List<WorldLayout> worlds, int trial) {
        int changes = FEWEST_CHANGES + trial % (MOST_CHANGES - FEWEST_CHANGES + 1);
        HexGraph edited = HexGraph.of(GraphEdits.random(graph, worlds.get(trial % worlds.size()), changes, trial));
        int brokenRules = worlds.stream().mapToInt(world -> LayoutValidator.violations(edited, world).size()).min().orElseThrow();
        long start = System.nanoTime();
        Tier2Outcome outcome = new Tier2Search().repair(edited, worlds, new SearchSettings(THREADS, WALL_SECONDS, BuildSettings.EDIT_REPAIR));
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        boolean repaired = outcome instanceof Witness && seconds <= WALL_SECONDS;
        return new Trial(changes, brokenRules, repaired, seconds, describe(outcome));
    }

    private static String describe(Tier2Outcome outcome) {
        return switch (outcome) {
            case Witness witness -> "repaired by seed " + witness.seed();
            case NoWitness none -> "NOT repaired after " + none.seedsTried() + " finished seeds, broken: " + none.closestViolations();
        };
    }
}
