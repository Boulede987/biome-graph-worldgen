package biomegraph.solver;

/** Time spent by the solves behind one result, model building included. */
public record SolveStats(double wallSeconds, double deterministicTime, int solves) {

    static final SolveStats NONE = new SolveStats(0, 0, 0);

    public SolveStats {
        if (!(wallSeconds >= 0) || !Double.isFinite(wallSeconds) || !(deterministicTime >= 0) || !Double.isFinite(deterministicTime) || solves < 0) {
            throw new IllegalArgumentException("solve stats must be finite and non-negative, got " + wallSeconds + " s, "
                + deterministicTime + " deterministic, " + solves + " solves");
        }
    }

    SolveStats plus(SolveStats next) {
        return new SolveStats(wallSeconds + next.wallSeconds, deterministicTime + next.deterministicTime, solves + next.solves);
    }
}
