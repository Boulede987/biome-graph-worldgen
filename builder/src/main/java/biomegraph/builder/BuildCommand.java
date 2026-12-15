package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

import biomegraph.hex.HexLattice;
import biomegraph.io.GraphReader;
import biomegraph.io.LayoutFile;
import biomegraph.tier1.HexGraph;

/**
 * {@code BuildCommand <graph file> <radius> <seed count> [cooling moves per hex] [reheat moves per hex] [reheats] [world folder]}:
 * builds seeds 0..count-1 from open maps and prints each outcome, then the success rate; built
 * worlds are saved to the folder when one is given. Measurement only.
 */
public final class BuildCommand {

    private static final String USAGE = "usage: BuildCommand <graph file> <radius> <seed count> [cooling moves per hex] [reheat moves per hex] [reheats] [world folder]";
    private static final int GRAPH = 0;
    private static final int RADIUS = 1;
    private static final int SEED_COUNT = 2;
    private static final int COOLING = 3;
    private static final int REHEAT_MOVES = 4;
    private static final int REHEATS = 5;
    private static final int WORLD_FOLDER = 6;
    private static final int REQUIRED = SEED_COUNT + 1;

    private BuildCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        CommandArguments parsed = new CommandArguments(arguments, USAGE, REQUIRED);
        HexGraph graph = HexGraph.of(GraphReader.read(parsed.file(GRAPH)));
        HexLattice lattice = HexLattice.of(parsed.positiveInt(RADIUS, "radius"));
        int seedCount = parsed.positiveInt(SEED_COUNT, "seed count");
        BuildSettings settings = settings(parsed);
        Optional<Path> worlds = parsed.has(WORLD_FOLDER) ? Optional.of(parsed.folder(WORLD_FOLDER)) : Optional.empty();
        System.out.printf(Locale.ROOT, "Build probe: radius %d, %d hexes, %d seeds, %s%n", lattice.radius(), lattice.cellCount(), seedCount, settings);
        int built = 0;
        for (long seed = 0; seed < seedCount; seed++) {
            built += buildSeed(graph, lattice, seed, settings, worlds) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "Built %d of %d%n", built, seedCount);
    }

    private static BuildSettings settings(CommandArguments parsed) {
        BuildSettings defaults = BuildSettings.EDITOR_CHECK;
        long cooling = parsed.has(COOLING) ? parsed.positiveLong(COOLING, "cooling moves per hex") : defaults.coolingMovesPerHex();
        long reheatMoves = parsed.has(REHEAT_MOVES) ? parsed.positiveLong(REHEAT_MOVES, "reheat moves per hex") : defaults.reheatMovesPerHex();
        int reheats = parsed.has(REHEATS) ? parsed.positiveInt(REHEATS, "reheats") : defaults.reheats();
        return new BuildSettings(cooling, defaults.startTemperature(), reheatMoves, defaults.reheatTemperatures(), reheats);
    }

    private static boolean buildSeed(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings, Optional<Path> worlds) throws IOException {
        long start = System.nanoTime();
        BuildResult result = new WorldBuilder().build(graph, lattice, seed, settings);
        BuildReport.print(seed, BuildReport.secondsSince(start), result);
        if (!(result instanceof Built world)) {
            return false;
        }
        if (worlds.isPresent()) {
            LayoutFile.write(world.layout(), worlds.get().resolve(worldFileName(lattice, seed)));
        }
        return true;
    }

    private static String worldFileName(HexLattice lattice, long seed) {
        return "world-r" + lattice.radius() + "-s" + seed + ".txt";
    }
}
