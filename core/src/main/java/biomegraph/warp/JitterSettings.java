package biomegraph.warp;

/**
 * How far hex borders are roughened: each side becomes a wavy line through {@code wavePointsPerSide}
 * points pushed sideways by up to {@code sideAmplitudeBlocks}, smoothed {@code smoothingRounds}
 * times; each corner moves by up to {@code cornerMoveBlocks}.
 */
public record JitterSettings(int wavePointsPerSide, double sideAmplitudeBlocks, double cornerMoveBlocks, int smoothingRounds) {

    /** Picked by the user from images; stronger jitter cuts specks off regions. */
    public static final JitterSettings WORLD = new JitterSettings(4, 28, 20, 3);

    public JitterSettings {
        SettingRules.requireAtLeast("the wave points per side", wavePointsPerSide, 1);
        SettingRules.requireAtLeast("the smoothing rounds", smoothingRounds, 0);
        SettingRules.requireFiniteNonNegative("the side amplitude", sideAmplitudeBlocks);
        SettingRules.requireFiniteNonNegative("the corner move", cornerMoveBlocks);
    }

    public JitterSettings scaled(double scale) {
        return new JitterSettings(wavePointsPerSide, sideAmplitudeBlocks * scale, cornerMoveBlocks * scale, smoothingRounds);
    }
}
