package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * The editor check: builds seeds 0, 1, 2, ... on several threads, from an open map or by repairing
 * worlds that were valid before an edit, and returns the lowest seed that builds. Threads take
 * seeds in order and drop a seed once it is above the best so far, so every lower seed has been
 * tried and the witness is the same for any thread count, unless the wall-clock cap cuts the
 * search short. A seed cut off by the cap still offers its best map's broken rules.
 */
public final class Tier2Search {

    private static final long NO_SEED = Long.MAX_VALUE;
    private static final long SHUTDOWN_GRACE_SECONDS = 10;
    private static final double MILLIS_PER_SECOND = 1000.0;

    /** One seed's attempt, which stops early once the condition holds. */
    private interface SeedAttempt {
        BuildResult run(long seed, BooleanSupplier stop);
    }

    /** A failed seed and its violations; the closest has the fewest, then the lowest seed. */
    private record Closest(long seed, List<LayoutViolation> violations) {

        static final Closest NONE = new Closest(NO_SEED, List.of());

        static Closest closer(Closest first, Closest second) {
            if (first.seed == NO_SEED) {
                return second;
            }
            if (second.seed == NO_SEED) {
                return first;
            }
            int byCount = Integer.compare(first.violations.size(), second.violations.size());
            if (byCount != 0) {
                return byCount < 0 ? first : second;
            }
            return first.seed < second.seed ? first : second;
        }
    }

    private record Found(long seed, WorldLayout layout) {

        static final Found NONE = new Found(NO_SEED, null);

        static Found lower(Found first, Found second) {
            return first.seed <= second.seed ? first : second;
        }
    }

    /** What the threads of one search share. */
    private record SearchState(AtomicLong nextSeed, AtomicLong tried, AtomicReference<Found> best, AtomicReference<Closest> closest) {

        SearchState() {
            this(new AtomicLong(), new AtomicLong(), new AtomicReference<>(Found.NONE), new AtomicReference<>(Closest.NONE));
        }

        long bestSeed() {
            return best.get().seed();
        }
    }

    public Tier2Outcome search(HexGraph graph, int radius, SearchSettings settings) {
        HexLattice lattice = HexLattice.of(radius);
        return searchSeeds(settings, (seed, stop) -> new WorldBuilder().build(graph, lattice, seed, settings.buildSettings(), stop));
    }

    /** Seed s repairs start world s modulo their count, each seed with its own random moves. */
    public Tier2Outcome repair(HexGraph graph, List<WorldLayout> starts, SearchSettings settings) {
        if (starts.isEmpty()) {
            throw new IllegalArgumentException("repair needs at least one start world");
        }
        List<WorldLayout> worlds = List.copyOf(starts);
        return searchSeeds(settings, (seed, stop) -> new WorldBuilder().repair(graph, startFor(worlds, seed), seed, settings.buildSettings(), stop));
    }

    /** Which start world a repair seed begins from. */
    public static int startIndex(int startCount, long seed) {
        return (int) Math.floorMod(seed, (long) startCount);
    }

    private static WorldLayout startFor(List<WorldLayout> worlds, long seed) {
        return Objects.requireNonNull(worlds.get(startIndex(worlds.size(), seed)));
    }

    private Tier2Outcome searchSeeds(SearchSettings settings, SeedAttempt attempt) {
        SearchState state = new SearchState();
        ExecutorService pool = Executors.newFixedThreadPool(settings.threads());
        List<Future<?>> workers = new ArrayList<>();
        for (int thread = 0; thread < settings.threads(); thread++) {
            workers.add(pool.submit(() -> buildSeedsOrStopAll(attempt, state, pool)));
        }
        pool.shutdown();
        awaitWithinCap(pool, settings.wallSeconds());
        rethrowWorkerFailures(workers);
        Found best = state.best().get();
        return best.seed() == NO_SEED ? new NoWitness(state.tried().get(), state.closest().get().violations()) : new Witness(best.seed(), best.layout());
    }

    /** A failing thread stops every other one at once, so the error does not wait for the cap. */
    private static void buildSeedsOrStopAll(SeedAttempt attempt, SearchState state, ExecutorService pool) {
        try {
            buildSeedsInOrder(attempt, state);
        } catch (RuntimeException failure) {
            pool.shutdownNow();
            throw failure;
        }
    }

    private static void buildSeedsInOrder(SeedAttempt attempt, SearchState state) {
        long seed = state.nextSeed().getAndIncrement();
        while (seed < state.bestSeed() && !Thread.currentThread().isInterrupted()) {
            long current = seed;
            BuildResult result = attempt.run(current, () -> Thread.currentThread().isInterrupted() || current > state.bestSeed());
            record(state, current, result);
            seed = state.nextSeed().getAndIncrement();
        }
    }

    /** A seed above the best is dropped; a seed cut off by the cap only offers its broken rules. */
    private static void record(SearchState state, long seed, BuildResult result) {
        if (seed > state.bestSeed()) {
            return;
        }
        boolean cutOff = Thread.currentThread().isInterrupted();
        if (!cutOff) {
            state.tried().incrementAndGet();
        }
        switch (result) {
            case Built built -> {
                if (!cutOff) {
                    state.best().accumulateAndGet(new Found(seed, built.layout()), Found::lower);
                }
            }
            case Failed failed -> state.closest().accumulateAndGet(new Closest(seed, failed.violations()), Closest::closer);
        }
    }

    /** Past the cap, workers are interrupted; the annealer stops within its next check. */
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
            if (!worker.isDone()) {
                throw new IllegalStateException("a build thread is still running after the pool terminated");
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
