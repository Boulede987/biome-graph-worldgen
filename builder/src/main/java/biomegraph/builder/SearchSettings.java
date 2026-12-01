package biomegraph.builder;

/** Editor check settings: worker threads, the wall-clock cap, and the build settings per seed. */
public record SearchSettings(int threads, double wallSeconds, BuildSettings buildSettings) {

    public SearchSettings {
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be >= 1, got " + threads);
        }
        if (!(wallSeconds > 0)) {
            throw new IllegalArgumentException("wallSeconds must be > 0, got " + wallSeconds);
        }
    }
}
