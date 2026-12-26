package biomegraph.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import biomegraph.builder.SeedGeneration.Generated;
import biomegraph.io.GraphReader;
import biomegraph.io.LibraryWorlds;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;
import biomegraph.warp.BentWorld;
import biomegraph.warp.WarpSettings;
import biomegraph.warp.WorldBender;

/**
 * {@code BendImageCommand <graph file> <seed count> <output folder> [<scale>...]}: generates the
 * worlds of player seeds 0..count-1 as the game does, bends and jitters each at every scale of the
 * world's setting (by default the world's own scales), writes {@code seed-<seed>-scale-<scale>.png}
 * per pair and prints whether each keeps the world legal, its first broken rule, its time and its fingerprint.
 */
public final class BendImageCommand {

    private static final String USAGE = "usage: BendImageCommand <graph file> <seed count> <output folder> [<scale>...]";
    private static final int GRAPH = 0;
    private static final int SEED_COUNT = 1;
    private static final int OUTPUT = 2;
    private static final int FIRST_SCALE = 3;
    private static final int REQUIRED = OUTPUT + 1;

    private BendImageCommand() {
    }

    public static void main(String[] arguments) throws IOException, InterruptedException {
        CommandArguments parsed = new CommandArguments(arguments, USAGE, REQUIRED);
        Path graphFile = parsed.file(GRAPH);
        int seedCount = parsed.positiveInt(SEED_COUNT, "seed count");
        Path output = parsed.folder(OUTPUT);
        List<Double> scales = scales(parsed);
        HexGraph graph = HexGraph.of(GraphReader.read(graphFile));
        List<WorldLayout> libraryLayouts = LibraryWorlds.check(graph, graphFile).validLayouts();
        WorldGenerator generator = new WorldGenerator(VarietySettings.WORLD_CREATION);
        int[] passes = new int[scales.size()];
        for (Generated generated : SeedGeneration.generateAll(graph, libraryLayouts, generator, seedCount)) {
            bendAll(graph, generated, scales, output, passes);
        }
        for (int index = 0; index < scales.size(); index++) {
            System.out.printf(Locale.ROOT, "scale %s: %d of %d seeds legal%n", scales.get(index), passes[index], seedCount);
        }
        System.out.println("images in " + output.toAbsolutePath().normalize());
    }

    private static List<Double> scales(CommandArguments parsed) {
        if (!parsed.has(FIRST_SCALE)) {
            return WarpSettings.WORLD.scalesStrongestFirst();
        }
        List<Double> scales = new ArrayList<>();
        for (int index = FIRST_SCALE; index < parsed.count(); index++) {
            addNew(scales, parsed.nonNegativeDouble(index, "scale"));
        }
        return scales;
    }

    /** A repeated scale would overwrite its own image and count twice. */
    private static void addNew(List<Double> scales, double scale) {
        if (scales.contains(scale)) {
            throw new IllegalArgumentException("scale " + scale + " is given twice; " + USAGE);
        }
        scales.add(scale);
    }

    private static void bendAll(HexGraph graph, Generated generated, List<Double> scales, Path output, int[] passes) throws IOException {
        WorldLayout layout = generated.world().layout();
        System.out.printf(Locale.ROOT, "seed %d: world %s generated in %.1f s%n", generated.seed(), LayoutHash.of(layout), generated.seconds());
        for (int index = 0; index < scales.size(); index++) {
            passes[index] += bendOne(graph, generated.seed(), layout, scales.get(index), output) ? 1 : 0;
        }
    }

    private static boolean bendOne(HexGraph graph, long seed, WorldLayout layout, double scale, Path output) throws IOException {
        long startNanos = System.nanoTime();
        BentWorld bent = WorldBender.attempt(graph, layout, seed, scale, WarpSettings.WORLD, SeedGeneration.THREADS);
        double seconds = BuildReport.secondsSince(startNanos);
        Path image = output.resolve(String.format(Locale.ROOT, "seed-%d-scale-%s.png", seed, scale));
        BentMapImage.write(graph, layout, bent.map().raster(), image);
        String verdict = bent.passes() ? "legal" : bent.violations().size() + " broken rules, first: " + bent.violations().get(0);
        System.out.printf(Locale.ROOT, "  scale %s: %s; %.1f s; raster %s%n", scale, verdict, seconds, bent.map().raster().fingerprint());
        return bent.passes();
    }
}
