package biomegraph.builder;

import java.util.Locale;

import biomegraph.layout.LayoutHash;

/** One line per attempt for the command-line probes: seed, time, moves, regions, and the world hash or the first broken rules. */
final class BuildReport {

    private static final int MAX_VIOLATIONS_SHOWN = 5;
    private static final double NANOS_PER_SECOND = 1e9;

    private BuildReport() {
    }

    static double secondsSince(long startNanos) {
        return (System.nanoTime() - startNanos) / NANOS_PER_SECOND;
    }

    static void print(long seed, double seconds, BuildResult result) {
        BuildStats stats = result.stats();
        System.out.printf(Locale.ROOT, "seed %d: %.1f s, %d moves, %d regions, %s%n", seed, seconds, stats.movesMade(), stats.regionCount(), outcome(result));
    }

    private static String outcome(BuildResult result) {
        return switch (result) {
            case Built built -> "BUILT " + LayoutHash.of(built.layout());
            case Failed failed -> "FAILED, cost " + failed.stats().finalCost() + ", " + failed.violations().size() + " broken rules "
                + failed.violations().stream().limit(MAX_VIOLATIONS_SHOWN).toList();
        };
    }
}
