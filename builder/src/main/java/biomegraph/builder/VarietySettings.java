package biomegraph.builder;

import java.util.Objects;

/**
 * A variety chain's budget, in moves only: the moves per hex the whole chain may spend, the size of
 * each step, and the repair budget per step. The chain stops before a step that could overrun its
 * total, so the total bounds its time.
 */
public record VarietySettings(long chainMovesPerHex, int swapsPerStep, int discRadius, BuildSettings stepRepair) {

    /** Probe 2026-12-16: steps of 3 region swaps, or of a radius-10 disc, reached the library worlds' own variety at R 40. */
    private static final int WORLD_CREATION_SWAPS = 3;
    private static final int WORLD_CREATION_DISC_RADIUS = 10;
    /** Measured 2026-12-19 on the development machine, 6 seeds side by side: 36 000 per hex at R 40 takes 45 to 58 s. */
    private static final long WORLD_CREATION_CHAIN_MOVES_PER_HEX = 36_000;

    public static final VarietySettings WORLD_CREATION = new VarietySettings(WORLD_CREATION_CHAIN_MOVES_PER_HEX, WORLD_CREATION_SWAPS,
        WORLD_CREATION_DISC_RADIUS, BuildSettings.VARIETY_STEP_REPAIR);

    public VarietySettings {
        Objects.requireNonNull(stepRepair, "step repair settings");
        BuildSettings.requireMoves(chainMovesPerHex, "chain");
        if (swapsPerStep < 1 || discRadius < 1) {
            throw new IllegalArgumentException("swaps and disc radius must be >= 1, got " + swapsPerStep + " and " + discRadius);
        }
    }

    /** The most moves one step's repair can make on a map of this many hexes. */
    long stepMovesAtMost(int hexCount) {
        long perHex = Math.addExact(stepRepair.coolingMovesPerHex(), Math.multiplyExact(stepRepair.reheats(), stepRepair.reheatMovesPerHex()));
        return Math.multiplyExact(perHex, hexCount);
    }
}
