package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

import biomegraph.hex.HexLattice;
import biomegraph.io.GraphReader;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;

/**
 * {@code BuildCommand <graph file> <radius> <seed count> [placement steps] [repair steps]}: builds
 * seeds 0..count-1 at one radius and prints each outcome and the success rate. Measurement only.
 */
public final class BuildCommand {

    private static final int MAX_VIOLATIONS_SHOWN = 5;

    private BuildCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 3) {
            throw new IllegalArgumentException("usage: BuildCommand <graph file> <radius> <seed count> [placement steps] [repair steps]");
        }
        HexGraph graph = HexGraph.of(GraphReader.read(Path.of(arguments[0])));
        HexLattice lattice = HexLattice.of(Integer.parseInt(arguments[1]));
        int seeds = Integer.parseInt(arguments[2]);
        BuildBudget budget = new BuildBudget(
            arguments.length > 3 ? Long.parseLong(arguments[3]) : BuildBudget.EDITOR_CHECK.placementSteps(),
            arguments.length > 4 ? Long.parseLong(arguments[4]) : BuildBudget.EDITOR_CHECK.repairSteps());
        System.out.println("Build probe: radius " + lattice.radius() + ", " + lattice.cellCount() + " cells, " + seeds + " seeds, " + budget);
        int built = 0;
        for (long seed = 0; seed < seeds; seed++) {
            built += buildOne(graph, lattice, seed, budget) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "Built %d of %d%n", built, seeds);
    }

    private static boolean buildOne(HexGraph graph, HexLattice lattice, long seed, BuildBudget budget) {
        long start = System.nanoTime();
        BuildResult result = new WorldBuilder().build(graph, lattice, seed, budget);
        double seconds = (System.nanoTime() - start) / 1e9;
        String outcome = switch (result) {
            case Built built -> "BUILT " + LayoutHash.of(built.layout());
            case Failed failed -> "FAILED, " + failed.unclaimedCells() + " unclaimed, "
                + failed.violations().size() + " violations " + failed.violations().stream().limit(MAX_VIOLATIONS_SHOWN).toList();
        };
        System.out.printf(Locale.ROOT, "seed %d: %.1f s, %s, %s%n", seed, seconds, result.stats(), outcome);
        return result instanceof Built;
    }
}
