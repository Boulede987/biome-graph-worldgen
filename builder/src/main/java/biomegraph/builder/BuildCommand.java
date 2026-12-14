package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import biomegraph.hex.HexLattice;
import biomegraph.io.GraphReader;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;

/**
 * {@code BuildCommand <graph file> <radius> <seed count> [placement steps] [repair steps] [copy fill]}:
 * builds seeds 0..count-1 at one radius and prints each outcome, its region count, the biomes
 * with copies and the holes a failed seed leaves, then the success rate. Measurement only.
 */
public final class BuildCommand {

    private static final int MAX_VIOLATIONS_SHOWN = 5;
    private static final String USAGE = "usage: BuildCommand <graph file> <radius> <seed count> [placement steps] [repair steps] [copy fill]";

    private BuildCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 3) {
            throw new IllegalArgumentException(USAGE);
        }
        HexGraph graph = HexGraph.of(GraphReader.read(Path.of(arguments[0])));
        HexLattice lattice = HexLattice.of(Integer.parseInt(arguments[1]));
        int seeds = Integer.parseInt(arguments[2]);
        BuildSettings defaults = BuildSettings.EDITOR_CHECK;
        BuildSettings settings = new BuildSettings(
            arguments.length > 3 ? Long.parseLong(arguments[3]) : defaults.placementSteps(),
            arguments.length > 4 ? Long.parseLong(arguments[4]) : defaults.repairSteps(),
            arguments.length > 5 ? Double.parseDouble(arguments[5]) : defaults.copyFill());
        System.out.println("Build probe: radius " + lattice.radius() + ", " + lattice.cellCount() + " cells, " + seeds + " seeds, " + settings);
        int built = 0;
        for (long seed = 0; seed < seeds; seed++) {
            built += buildOne(graph, lattice, seed, settings) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "Built %d of %d%n", built, seeds);
    }

    private static boolean buildOne(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings) {
        long start = System.nanoTime();
        BuildResult result = new WorldBuilder().build(graph, lattice, seed, settings);
        double seconds = (System.nanoTime() - start) / 1e9;
        String outcome = switch (result) {
            case Built built -> "BUILT " + LayoutHash.of(built.layout());
            case Failed failed -> "FAILED, " + failed.unclaimedCells() + " unclaimed, "
                + failed.violations().size() + " violations " + failed.violations().stream().limit(MAX_VIOLATIONS_SHOWN).toList();
        };
        BuildStats stats = result.stats();
        System.out.printf(Locale.ROOT, "seed %d: %.1f s, conflicts %d, cost %d then %d, %d regions (%d added for holes), copies %s, %s%n", seed,
            seconds, stats.placementConflicts(), stats.costAfterGrowth(), stats.finalCost(), stats.regionCount(), stats.addedRegions(),
            copies(graph, stats), outcome);
        if (result instanceof Failed failed && !failed.holes().isEmpty()) {
            HoleReport.lines(failed.holes()).forEach(System.out::println);
        }
        return result instanceof Built;
    }

    /** Biomes with more than one region, as name x count. */
    private static List<String> copies(HexGraph graph, BuildStats stats) {
        List<String> copies = new ArrayList<>();
        for (int biome = 0; biome < stats.regionsPerBiome().size(); biome++) {
            int regions = stats.regionsPerBiome().get(biome);
            if (regions > 1) {
                copies.add(graph.biomes().get(biome).id() + " x" + regions);
            }
        }
        return copies;
    }
}
