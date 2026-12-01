package biomegraph.solver;

/**
 * CP-SAT run settings for the whole conflict search: worker cap, seed, and two budgets shared by every
 * solve. The deterministic budget keeps results machine-independent; the wall-clock cap is the
 * editor's promise to the user.
 */
public record SolverSettings(int workers, int randomSeed, double maxDeterministicTime, double maxWallSeconds) {

    private static final int EDITOR_WORKERS = 6;
    private static final int EDITOR_SEED = 0;
    private static final double EDITOR_WALL_SECONDS = 60;
    /** CP-SAT's deterministic units track seconds of one core only roughly; set to the wall cap so the wall cap normally rules. */
    private static final double EDITOR_DETERMINISTIC_TIME = 60;

    public static final SolverSettings EDITOR_CHECK = new SolverSettings(EDITOR_WORKERS, EDITOR_SEED, EDITOR_DETERMINISTIC_TIME, EDITOR_WALL_SECONDS);

    public SolverSettings {
        if (workers < 1) {
            throw new IllegalArgumentException("workers must be >= 1, got " + workers);
        }
        requirePositiveFinite("maxDeterministicTime", maxDeterministicTime);
        requirePositiveFinite("maxWallSeconds", maxWallSeconds);
    }

    /** What is left after {@code used}. */
    SolverSettings remainingAfter(SolveStats used) {
        if (exhaustedBy(used)) {
            throw new IllegalStateException("budget " + this + " already spent by " + used);
        }
        return new SolverSettings(workers, randomSeed, maxDeterministicTime - used.deterministicTime(), maxWallSeconds - used.wallSeconds());
    }

    boolean exhaustedBy(SolveStats used) {
        return used.deterministicTime() >= maxDeterministicTime || used.wallSeconds() >= maxWallSeconds;
    }

    SolverSettings withWorkers(int otherWorkers) {
        return new SolverSettings(otherWorkers, randomSeed, maxDeterministicTime, maxWallSeconds);
    }

    private static void requirePositiveFinite(String name, double value) {
        if (!(value > 0) || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be positive and finite, got " + value);
        }
    }
}
