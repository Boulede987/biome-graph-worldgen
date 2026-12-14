package biomegraph.builder;

/** How hole clearing is retried: at most this many rounds, the release radius in hexes, and the steps of each repair inside a round. */
public record ClearingSettings(int rounds, int radius, long repairSteps) {

    /** Many short rounds build far more seeds than a few long ones, at less cost per seed. */
    public static final ClearingSettings DEFAULT = new ClearingSettings(1_500, 3, 25_000);
    public static final ClearingSettings NONE = new ClearingSettings(0, 1, 0);

    public ClearingSettings {
        if (rounds < 0 || radius < 1 || repairSteps < 0) {
            throw new IllegalArgumentException("clearing needs rounds >= 0, radius >= 1 and repair steps >= 0, got "
                + rounds + ", " + radius + " and " + repairSteps);
        }
    }
}
