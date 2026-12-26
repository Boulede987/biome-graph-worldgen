package biomegraph.warp;

import java.util.SplittableRandom;

/**
 * One hex side as a wavy line between its two moved corners: wave points pushed sideways, faded to
 * nothing at the corners, then corner-cut (Chaikin) into a smooth curve. Built in one canonical
 * direction, so both hexes on the side get the same points. Offsets run along the normal
 * {@code (-chordZ, chordX)}; a positive one pushes the line into the hex on that side, so the hex on
 * the other side gains. The random wave adds no net area; on top of it a smooth bump moves exactly
 * {@code tradedArea} square blocks to the hex opposite the normal.
 */
final class WavySide {

    /** From the old mod: every side keeps some wave, how much of its room varies. */
    private static final double MINIMUM_INTENSITY = 0.6;
    private static final double CUT_NEAR = 0.75;
    private static final double CUT_FAR = 0.25;
    /** Squared sine: at a corner two sides meet at about 120 degrees, a plain sine lets their waves cross. */
    private static final double FADE_POWER = 2;

    private final double[] blockX;
    private final double[] blockZ;

    private WavySide(double[] blockX, double[] blockZ) {
        this.blockX = blockX;
        this.blockZ = blockZ;
    }

    static WavySide between(BentPoint start, BentPoint end, JitterSettings settings, SplittableRandom random, double tradedArea) {
        int points = settings.wavePointsPerSide();
        double chordX = end.blockX() - start.blockX();
        double chordZ = end.blockZ() - start.blockZ();
        double length = Math.hypot(chordX, chordZ);
        double[] along = new double[points + 2];
        double[] fade = new double[points + 2];
        double[] wave = new double[points + 2];
        double room = settings.sideAmplitudeBlocks() * (MINIMUM_INTENSITY + (1 - MINIMUM_INTENSITY) * random.nextDouble());
        along[points + 1] = length;
        for (int index = 1; index <= points; index++) {
            double fraction = index / (points + 1.0);
            along[index] = fraction * length;
            fade[index] = Math.pow(Math.sin(Math.PI * fraction), FADE_POWER);
            wave[index] = room * fade[index] * (2 * random.nextDouble() - 1);
        }
        int rounds = settings.smoothingRounds();
        double[] smoothAlong = smooth(along, rounds);
        double fadeArea = areaUnder(smoothAlong, smooth(fade, rounds));
        double bumpHeight = tradedArea / fadeArea;
        double[] offsets = areaNeutral(wave, fade, room, Math.abs(bumpHeight), areaUnder(smoothAlong, smooth(wave, rounds)) / fadeArea);
        for (int index = 1; index <= points; index++) {
            offsets[index] += bumpHeight * fade[index];
        }
        return placed(start, end, chordX / length, chordZ / length, smoothAlong, smooth(offsets, rounds));
    }

    /**
     * The wave minus its share of the fade profile, scaled back under the room the bump leaves it;
     * scaling keeps the area 0. The bump itself is not capped: a side shortened by its moved corners
     * may need more than its room to trade its area (4.6% of sides, up to 43 blocks more, measured).
     */
    private static double[] areaNeutral(double[] wave, double[] fade, double room, double bumpHeight, double fadeShare) {
        double[] neutral = new double[wave.length];
        double scale = 1;
        for (int index = 1; index < wave.length - 1; index++) {
            neutral[index] = wave[index] - fadeShare * fade[index];
            double allowed = Math.max(0, room - bumpHeight) * fade[index];
            if (Math.abs(neutral[index]) > allowed) {
                scale = Math.min(scale, allowed / Math.abs(neutral[index]));
            }
        }
        for (int index = 1; index < wave.length - 1; index++) {
            neutral[index] *= scale;
        }
        return neutral;
    }

    /** Chaikin corner cutting, end points kept; linear, so it keeps the along/offset split. */
    private static double[] smooth(double[] values, int rounds) {
        double[] current = values;
        for (int round = 0; round < rounds; round++) {
            current = cutOnce(current);
        }
        return current;
    }

    private static double[] cutOnce(double[] values) {
        double[] cut = new double[2 * values.length];
        cut[0] = values[0];
        for (int index = 0; index < values.length - 1; index++) {
            cut[2 * index + 1] = CUT_NEAR * values[index] + CUT_FAR * values[index + 1];
            cut[2 * index + 2] = CUT_FAR * values[index] + CUT_NEAR * values[index + 1];
        }
        cut[cut.length - 1] = values[values.length - 1];
        return cut;
    }

    /** Signed area between the chord and the line, by trapezoids. */
    private static double areaUnder(double[] along, double[] offsets) {
        double area = 0;
        for (int index = 0; index < along.length - 1; index++) {
            area += (along[index + 1] - along[index]) * (offsets[index] + offsets[index + 1]) / 2;
        }
        return area;
    }

    /** End points set to the corners exactly, so the next side starts where this one stops. */
    private static WavySide placed(BentPoint start, BentPoint end, double unitX, double unitZ, double[] along, double[] offsets) {
        double normalX = -unitZ;
        double normalZ = unitX;
        double[] blockX = new double[along.length];
        double[] blockZ = new double[along.length];
        for (int index = 0; index < along.length; index++) {
            blockX[index] = start.blockX() + unitX * along[index] + normalX * offsets[index];
            blockZ[index] = start.blockZ() + unitZ * along[index] + normalZ * offsets[index];
        }
        blockX[0] = start.blockX();
        blockZ[0] = start.blockZ();
        blockX[along.length - 1] = end.blockX();
        blockZ[along.length - 1] = end.blockZ();
        return new WavySide(blockX, blockZ);
    }

    int pointCount() {
        return blockX.length;
    }

    double blockX(int point) {
        return blockX[point];
    }

    double blockZ(int point) {
        return blockZ[point];
    }
}
