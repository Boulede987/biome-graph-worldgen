package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Measurement for the NEEDS row of the full-map builder: build rates on graphs derived from random
 * worlds, each build stopped at the time the old builder averaged per build (increment 5 report:
 * 44 s loose at R 20, 18 s exact at R 12). Run with {@code ./gradlew :builder:witnessRateProbe}.
 * Six builds run at once, so each is timed under load; the old builder was timed alone, which makes
 * these rates conservative.
 */
public final class WitnessRateProbe {

    private static final int THREADS = 6;
    private static final long FIRST_GRAPH = 101;
    private static final int BUILD_SEEDS = 3;
    private static final double NANOS_PER_SECOND = 1e9;

    private enum Witness { LOOSE, EXACT }

    private record Batch(String name, Witness witness, int radius, int biomes, int graphs, double secondsPerBuild) {
    }

    private static final List<Batch> BATCHES = List.of(
        new Batch("loose R20", Witness.LOOSE, 20, 25, 12, 44),
        new Batch("exact R12", Witness.EXACT, 12, 14, 10, 18));

    private WitnessRateProbe() {
    }

    public static void main(String[] arguments) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (Batch batch : BATCHES) {
                measure(batch, pool);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static void measure(Batch batch, ExecutorService pool) throws Exception {
        List<Callable<OptionalDouble>> builds = new ArrayList<>();
        for (long graphSeed = FIRST_GRAPH; graphSeed < FIRST_GRAPH + batch.graphs(); graphSeed++) {
            addBuilds(batch, graphSeed, builds);
        }
        List<Double> seconds = new ArrayList<>();
        for (Future<OptionalDouble> build : pool.invokeAll(builds)) {
            build.get().ifPresent(seconds::add);
        }
        seconds.sort(null);
        System.out.printf(Locale.ROOT, "%s: %d of %d built within %.0f s each, median %.1f s%n", batch.name(), seconds.size(), builds.size(),
            batch.secondsPerBuild(), seconds.isEmpty() ? Double.NaN : seconds.get(seconds.size() / 2));
    }

    private static void addBuilds(Batch batch, long graphSeed, List<Callable<OptionalDouble>> builds) {
        WorldLayout world = RandomLayouts.grow(batch.radius(), batch.biomes(), graphSeed);
        HexGraph graph = HexGraph.of(batch.witness() == Witness.LOOSE ? WitnessGraphs.loose(world, graphSeed) : WitnessGraphs.exact(world));
        for (long seed = 1; seed <= BUILD_SEEDS; seed++) {
            long buildSeed = seed;
            builds.add(() -> timedBuild(graph, batch, buildSeed));
        }
    }

    /** Seconds the build took, empty when it failed or ran past its time. */
    private static OptionalDouble timedBuild(HexGraph graph, Batch batch, long seed) {
        long start = System.nanoTime();
        long deadline = start + Math.round(batch.secondsPerBuild() * NANOS_PER_SECOND);
        BuildResult result = new WorldBuilder().build(graph, HexLattice.of(batch.radius()), seed, BuildSettings.EDITOR_CHECK, () -> System.nanoTime() > deadline);
        double seconds = (System.nanoTime() - start) / NANOS_PER_SECOND;
        return result instanceof Built && seconds <= batch.secondsPerBuild() ? OptionalDouble.of(seconds) : OptionalDouble.empty();
    }
}
