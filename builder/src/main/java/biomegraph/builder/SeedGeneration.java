package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Generates the worlds of player seeds 0..count-1, several seeds side by side; each seed itself runs on one thread. */
final class SeedGeneration {

    /** The tools' thread count: leaves the machine's other cores free while they run. */
    static final int THREADS = 6;

    record Generated(long seed, GeneratedWorld world, double seconds) {
    }

    private SeedGeneration() {
    }

    static List<Generated> generateAll(HexGraph graph, List<WorldLayout> libraryLayouts, WorldGenerator generator, int seedCount)
        throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Callable<Generated>> tasks = new ArrayList<>();
            for (long seed = 0; seed < seedCount; seed++) {
                long playerSeed = seed;
                tasks.add(() -> timed(graph, libraryLayouts, generator, playerSeed));
            }
            List<Generated> results = new ArrayList<>();
            List<Future<Generated>> futures = pool.invokeAll(tasks);
            for (int seed = 0; seed < futures.size(); seed++) {
                results.add(resultOf(futures.get(seed), seed));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private static Generated resultOf(Future<Generated> future, int seed) throws InterruptedException {
        try {
            return future.get();
        } catch (ExecutionException failure) {
            throw new IllegalStateException("player seed " + seed + " failed: " + failure.getCause(), failure.getCause());
        }
    }

    private static Generated timed(HexGraph graph, List<WorldLayout> libraryLayouts, WorldGenerator generator, long seed) {
        long startNanos = System.nanoTime();
        GeneratedWorld world = generator.generate(graph, libraryLayouts, seed);
        return new Generated(seed, world, BuildReport.secondsSince(startNanos));
    }
}
