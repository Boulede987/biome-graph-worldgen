package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import biomegraph.builder.SeedGeneration.Generated;
import biomegraph.io.GraphReader;
import biomegraph.io.LibraryWorlds;
import biomegraph.layout.LayoutDistance;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.VarietyReport;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * {@code GenerateCommand <graph file> <seed count> [<chain moves per hex> <repair moves per hex> <repairs per step>]}:
 * generates the worlds of player seeds 0..count-1 from the graph's library worlds, several seeds at a
 * time, and prints each world's hash, time and distance to the closest library world, then the variety
 * report. The three budgets, given together or not at all, override the world-creation preset.
 */
public final class GenerateCommand {

    private static final String USAGE =
        "usage: GenerateCommand <graph file> <seed count> [<chain moves per hex> <repair moves per hex> <repairs per step>]";
    private static final int GRAPH = 0;
    private static final int SEED_COUNT = 1;
    private static final int CHAIN_MOVES = 2;
    private static final int REPAIR_MOVES = 3;
    private static final int REPAIRS = 4;
    private static final int REQUIRED = SEED_COUNT + 1;
    private static final int WITH_BUDGETS = REPAIRS + 1;

    private GenerateCommand() {
    }

    public static void main(String[] arguments) throws IOException, InterruptedException {
        if (arguments.length != REQUIRED && arguments.length != WITH_BUDGETS) {
            throw new IllegalArgumentException(USAGE);
        }
        CommandArguments parsed = new CommandArguments(arguments, USAGE, REQUIRED);
        Path graphFile = parsed.file(GRAPH);
        int seedCount = parsed.positiveInt(SEED_COUNT, "seed count");
        WorldGenerator generator = new WorldGenerator(settings(parsed));
        HexGraph graph = HexGraph.of(GraphReader.read(graphFile));
        List<WorldLayout> libraryLayouts = LibraryWorlds.check(graph, graphFile).validLayouts();
        if (libraryLayouts.size() < VarietyReport.SMALLEST_LIBRARY) {
            throw new IllegalArgumentException("the variety report needs at least " + VarietyReport.SMALLEST_LIBRARY + " valid library worlds, "
                + graphFile + " has " + libraryLayouts.size());
        }
        List<WorldLayout> generatedLayouts = new ArrayList<>();
        for (Generated result : SeedGeneration.generateAll(graph, libraryLayouts, generator, seedCount)) {
            requireValid(graph, result);
            printWorld(libraryLayouts, result);
            generatedLayouts.add(result.world().layout());
        }
        printReport(VarietyReport.of(libraryLayouts, generatedLayouts));
    }

    private static VarietySettings settings(CommandArguments parsed) {
        VarietySettings preset = VarietySettings.WORLD_CREATION;
        if (!parsed.has(CHAIN_MOVES)) {
            return preset;
        }
        BuildSettings presetRepair = preset.stepRepair();
        BuildSettings repair = new BuildSettings(presetRepair.coolingMovesPerHex(), presetRepair.startTemperature(),
            parsed.positiveLong(REPAIR_MOVES, "repair moves per hex"), presetRepair.reheatTemperatures(), parsed.positiveInt(REPAIRS, "repairs per step"));
        return new VarietySettings(parsed.positiveLong(CHAIN_MOVES, "chain moves per hex"), preset.swapsPerStep(), preset.discRadius(), repair);
    }

    private static void requireValid(HexGraph graph, Generated result) {
        List<LayoutViolation> violations = LayoutValidator.violations(graph, result.world().layout());
        if (!violations.isEmpty()) {
            throw new IllegalStateException("player seed " + result.seed() + " generated an invalid world: " + violations);
        }
    }

    private static void printWorld(List<WorldLayout> libraryLayouts, Generated result) {
        GeneratedWorld world = result.world();
        LayoutDistance closest = LayoutDistance.closest(world.layout(), libraryLayouts);
        System.out.printf(Locale.ROOT, "seed %d: %s in %.1f s, from library world %d, %d steps kept, %d dropped, %d moves; ",
            result.seed(), LayoutHash.of(world.layout()), result.seconds(), world.startIndex(), world.keptSteps(), world.droppedSteps(), world.movesMade());
        System.out.printf(Locale.ROOT, "closest library world: pairs %.0f%%, place %.0f%%%n", closest.sharedPairsPercent(), closest.samePlacePercent());
    }

    private static void printReport(VarietyReport report) {
        System.out.printf(Locale.ROOT, "library worlds against each other: pairs up to %.0f%%, place up to %.0f%%%n",
            VarietyReport.highest(report.library(), LayoutDistance::sharedPairsPercent),
            VarietyReport.highest(report.library(), LayoutDistance::samePlacePercent));
        System.out.printf(Locale.ROOT, "generated to closest library world: median pairs %.0f%%, median place %.0f%%: %s%n",
            VarietyReport.median(report.toClosestLibrary(), LayoutDistance::sharedPairsPercent),
            VarietyReport.median(report.toClosestLibrary(), LayoutDistance::samePlacePercent),
            report.medianWithinLibraryRange() ? "within the library worlds' range" : "MORE ALIKE than the library worlds");
        if (!report.betweenGenerated().isEmpty()) {
            printBetweenGenerated(report.betweenGenerated());
        }
    }

    private static void printBetweenGenerated(List<LayoutDistance> distances) {
        System.out.printf(Locale.ROOT, "generated against each other: median pairs %.0f%%, median place %.0f%%, most alike pair %.0f%% / %.0f%%%n",
            VarietyReport.median(distances, LayoutDistance::sharedPairsPercent), VarietyReport.median(distances, LayoutDistance::samePlacePercent),
            VarietyReport.highest(distances, LayoutDistance::sharedPairsPercent), VarietyReport.highest(distances, LayoutDistance::samePlacePercent));
    }
}
