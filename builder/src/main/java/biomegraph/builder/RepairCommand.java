package biomegraph.builder;

import java.io.IOException;
import java.util.Locale;

import biomegraph.io.GraphReader;
import biomegraph.io.LayoutFile;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * {@code RepairCommand <graph file> <world file> <seed count>}: repairs a library world under a graph,
 * possibly edited since the world was valid, with seeds 0..count-1, one at a time and with no time
 * cap, and prints each outcome. Measurement only; the editor check repairs on several threads.
 */
public final class RepairCommand {

    private static final String USAGE = "usage: RepairCommand <graph file> <world file> <seed count>";
    private static final int GRAPH = 0;
    private static final int WORLD = 1;
    private static final int SEED_COUNT = 2;
    private static final int REQUIRED = SEED_COUNT + 1;

    private RepairCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        CommandArguments parsed = new CommandArguments(arguments, USAGE, REQUIRED);
        HexGraph graph = HexGraph.of(GraphReader.read(parsed.file(GRAPH)));
        WorldLayout start = LayoutFile.read(parsed.file(WORLD));
        int seedCount = parsed.positiveInt(SEED_COUNT, "seed count");
        int repaired = 0;
        for (long seed = 0; seed < seedCount; seed++) {
            repaired += repairSeed(graph, start, seed) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "Repaired %d of %d%n", repaired, seedCount);
    }

    private static boolean repairSeed(HexGraph graph, WorldLayout start, long seed) {
        long startNanos = System.nanoTime();
        BuildResult result = new WorldBuilder().repair(graph, start, seed, BuildSettings.EDIT_REPAIR);
        BuildReport.print(seed, BuildReport.secondsSince(startNanos), result);
        return result instanceof Built;
    }
}
