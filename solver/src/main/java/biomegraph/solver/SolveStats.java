package biomegraph.solver;

/** Measured cost of the solves behind one result, and how many cuts lazy rules added. */
public record SolveStats(double wallSeconds, double deterministicTime, int variables, int constraints, int solves, int cuts) {

    static final SolveStats NONE = new SolveStats(0, 0, 0, 0, 0, 0);

    /** Cost so far plus one more solve; model size is the latest one's. */
    public SolveStats plus(SolveStats next) {
        return new SolveStats(wallSeconds + next.wallSeconds, deterministicTime + next.deterministicTime, next.variables, next.constraints,
            solves + next.solves, cuts + next.cuts);
    }
}
