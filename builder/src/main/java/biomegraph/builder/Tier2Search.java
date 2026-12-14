package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * The editor check: builds seeds 0, 1, 2, ... on several threads and returns the lowest seed that
 * builds. Threads take seeds in order and stop once their seed is above the best so far, so every
 * lower seed has been tried and the witness is the same for any thread count, unless the
 * wall-clock cap cuts the search short.
 */
public final class Tier2Search {

    private static final long NO_SEED = Long.MAX_VALUE;
    private static final long SHUTDOWN_GRACE_SECONDS = 10;
    private static final double MILLIS_PER_SECOND = 1000.0;

    /** A failed seed and its holes; the closest is the one with the fewest unclaimed cells, then the lowest seed. */
    private record Closest(long seed, List<Hole> holes, int unclaimed) {

        static final Closest NONE = new Closest(NO_SEED, List.of(), Integer.MAX_VALUE);

        static Closest closer(Closest first, Closest second) {
            boolean firstWins = first.unclaimed < second.unclaimed || (first.unclaimed == second.unclaimed && first.seed < second.seed);
            return firstWins ? first : second;
        }
    }

    public Tier2Outcome search(HexGraph graph, int radius, SearchSettings settings) {
        HexLattice lattice = HexLattice.of(radius);
        AtomicLong nextSeed = new AtomicLong();
        AtomicLong bestSeed = new AtomicLong(NO_SEED);
        AtomicLong tried = new AtomicLong();
        Map<Long, WorldLayout> witnesses = new ConcurrentHashMap<>();
        AtomicReference<Closest> closest = new AtomicReference<>(Closest.NONE);
        ExecutorService pool = Executors.newFixedThreadPool(settings.threads());
        List<Future<?>> workers = new ArrayList<>();
        for (int thread = 0; thread < settings.threads(); thread++) {
            workers.add(pool.submit(() -> buildSeedsInOrder(graph, lattice, settings.buildSettings(), nextSeed, bestSeed, tried, witnesses, closest)));
        }
        pool.shutdown();
        awaitWithinCap(pool, settings.wallSeconds());
        rethrowWorkerFailures(workers);
        long best = bestSeed.get();
        return best == NO_SEED ? new NoWitness(tried.get(), closest.get().holes()) : new Witness(best, witnesses.get(best));
    }

    private static void buildSeedsInOrder(HexGraph graph, HexLattice lattice, BuildSettings buildSettings, AtomicLong nextSeed,
                                          AtomicLong bestSeed, AtomicLong tried, Map<Long, WorldLayout> witnesses,
                                          AtomicReference<Closest> closest) {
        WorldBuilder builder = new WorldBuilder();
        long seed = nextSeed.getAndIncrement();
        while (seed < bestSeed.get() && !Thread.currentThread().isInterrupted()) {
            BuildResult result = builder.build(graph, lattice, seed, buildSettings);
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
            tried.incrementAndGet();
            switch (result) {
                case Built built -> {
                    witnesses.put(seed, built.layout());
                    bestSeed.accumulateAndGet(seed, Math::min);
                }
                case Failed failed -> closest.accumulateAndGet(new Closest(seed, failed.holes(), failed.unclaimedCells()), Closest::closer);
            }
            seed = nextSeed.getAndIncrement();
        }
    }

    /** Past the cap, workers are interrupted; the build stages stop at their next step. */
    private static void awaitWithinCap(ExecutorService pool, double wallSeconds) {
        try {
            if (!pool.awaitTermination(Math.round(wallSeconds * MILLIS_PER_SECOND), TimeUnit.MILLISECONDS)) {
                pool.shutdownNow();
                if (!pool.awaitTermination(SHUTDOWN_GRACE_SECONDS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("build threads ignored the interrupt for " + SHUTDOWN_GRACE_SECONDS + " s");
                }
            }
        } catch (InterruptedException interrupted) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Tier 2 search interrupted", interrupted);
        }
    }

    private static void rethrowWorkerFailures(List<Future<?>> workers) {
        for (Future<?> worker : workers) {
            if (worker.isCancelled() || !worker.isDone()) {
                continue;
            }
            try {
                worker.get();
            } catch (ExecutionException failure) {
                throw new IllegalStateException("a build thread failed", failure.getCause());
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Tier 2 search interrupted", interrupted);
            }
        }
    }
}
