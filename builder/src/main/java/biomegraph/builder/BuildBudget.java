package biomegraph.builder;

/** Step limits per stage; steps, not seconds, so a seed builds the same world on every machine. */
public record BuildBudget(long placementSteps, long repairSteps) {

    /** Sized for the real graph at its fill radius; the editor check and the probe share it. */
    public static final BuildBudget EDITOR_CHECK = new BuildBudget(5_000, 5_000_000);

    public BuildBudget {
        if (placementSteps < 0 || repairSteps < 0) {
            throw new IllegalArgumentException("step budgets must be >= 0, got " + placementSteps + " and " + repairSteps);
        }
    }
}
