package biomegraph.solver;

/**
 * CP-SAT run settings. The budget is deterministic time, so the same seed behaves the same on every
 * machine; one worker plus a fixed seed makes the search itself deterministic. The wall-clock cap is a
 * safety stop only: with several workers CP-SAT can overrun the deterministic budget many times over.
 */
public record SolverSettings(int workers, int randomSeed, double maxDeterministicTime, double maxWallSeconds) {

    public SolverSettings {
        if (workers < 1) {
            throw new IllegalArgumentException("workers must be >= 1, got " + workers);
        }
        if (!(maxDeterministicTime > 0)) {
            throw new IllegalArgumentException("maxDeterministicTime must be > 0, got " + maxDeterministicTime);
        }
        if (!(maxWallSeconds > 0)) {
            throw new IllegalArgumentException("maxWallSeconds must be > 0, got " + maxWallSeconds);
        }
    }

    /** Same settings with what is left after {@code used}. */
    SolverSettings remainingAfter(SolveStats used) {
        return new SolverSettings(workers, randomSeed, maxDeterministicTime - used.deterministicTime(), maxWallSeconds - used.wallSeconds());
    }

    boolean exhaustedBy(SolveStats used) {
        return used.deterministicTime() >= maxDeterministicTime || used.wallSeconds() >= maxWallSeconds;
    }
}
