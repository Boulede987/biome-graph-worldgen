package biomegraph.builder;

/**
 * Per-seed build settings: step limits per stage, and the share of the map the region minima must
 * reach before copies stop. Steps, not seconds, so a seed builds the same world on every machine.
 */
public record BuildSettings(long placementSteps, long repairSteps, double copyFill, ClearingSettings clearing) {

    /** Sized for the real graph at its fill radius; the editor check and the probe share it. */
    public static final BuildSettings EDITOR_CHECK = new BuildSettings(5_000, 5_000_000, RegionPlan.DEFAULT_COPY_FILL);

    public BuildSettings {
        if (placementSteps < 0 || repairSteps < 0) {
            throw new IllegalArgumentException("step budgets must be >= 0, got " + placementSteps + " and " + repairSteps);
        }
        RegionPlan.requireCopyFill(copyFill);
    }

    /** With the default hole clearing. */
    public BuildSettings(long placementSteps, long repairSteps, double copyFill) {
        this(placementSteps, repairSteps, copyFill, ClearingSettings.DEFAULT);
    }
}
