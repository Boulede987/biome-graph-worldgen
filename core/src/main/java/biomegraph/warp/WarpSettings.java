package biomegraph.warp;

import java.util.List;

/**
 * How a world's borders are shaped: a gentle bend (waves; strength is the displacement, in blocks, of
 * one wave at the longest wavelength, shorter waves get {@code strength * (L / longest)^roughness})
 * under a jitter of every hex side and corner. Both are tried scaled together, strongest scale first.
 */
public record WarpSettings(int waveCount, double shortestWavelengthBlocks, double longestWavelengthBlocks, double roughness, int flowSteps,
                           double bendStrengthBlocks, JitterSettings jitter, List<Double> scalesStrongestFirst) {

    /** Waves and steps of the old mod's bend; strength and jitter picked by the user from images. */
    public static final WarpSettings WORLD = new WarpSettings(40, 40, 1_200, 0.8, 8, 10, JitterSettings.WORLD, List.of(1.0, 0.75, 0.5, 0.25, 0.0));

    public WarpSettings {
        scalesStrongestFirst = List.copyOf(scalesStrongestFirst);
        SettingRules.requireAtLeast("the wave count", waveCount, 1);
        SettingRules.requireAtLeast("the flow step count", flowSteps, 1);
        SettingRules.requireFinitePositive("the shortest wavelength", shortestWavelengthBlocks);
        SettingRules.requireFinitePositive("the longest wavelength", longestWavelengthBlocks);
        if (longestWavelengthBlocks < shortestWavelengthBlocks) {
            throw new IllegalArgumentException("the longest wavelength must not be shorter than the shortest, got " + shortestWavelengthBlocks + " and "
                + longestWavelengthBlocks);
        }
        SettingRules.requireFiniteNonNegative("roughness", roughness);
        SettingRules.requireFiniteNonNegative("the bend strength", bendStrengthBlocks);
        requireStrongestFirst(scalesStrongestFirst);
    }

    public WarpSettings withScales(List<Double> scales) {
        return new WarpSettings(waveCount, shortestWavelengthBlocks, longestWavelengthBlocks, roughness, flowSteps, bendStrengthBlocks, jitter, scales);
    }

    private static void requireStrongestFirst(List<Double> scales) {
        if (scales.isEmpty()) {
            throw new IllegalArgumentException("at least one scale is needed");
        }
        for (int index = 0; index < scales.size(); index++) {
            requireWeakerThanPrevious(scales, index);
        }
    }

    private static void requireWeakerThanPrevious(List<Double> scales, int index) {
        SettingRules.requireFiniteNonNegative("scale " + index + " of " + scales, scales.get(index));
        if (index > 0 && !(scales.get(index - 1) > scales.get(index))) {
            throw new IllegalArgumentException("scales must be strictly decreasing, got " + scales);
        }
    }
}
