package biomegraph.builder;

import java.util.SplittableRandom;

/**
 * Picks the move for each step: mostly single hexes, sometimes a biome change, rarely a split or a
 * merge, which change the number of regions, or a whole region moving elsewhere. One instance per
 * search thread, since the hex transfer keeps its own buffers.
 */
final class MoveMix implements Move {

    private static final double TRANSFER_SHARE = 0.95;
    private static final double SWAP_SHARE = 0.044;
    private static final double SPLIT_SHARE = 0.002;
    private static final double MERGE_SHARE = 0.002;
    private static final double RELOCATION_SHARE = 0.002;
    private static final double SHARE_TOLERANCE = 1e-9;
    private static final double SWAP_CUTOFF = TRANSFER_SHARE + SWAP_SHARE;
    private static final double SPLIT_CUTOFF = SWAP_CUTOFF + SPLIT_SHARE;
    private static final double MERGE_CUTOFF = SPLIT_CUTOFF + MERGE_SHARE;

    static {
        if (Math.abs(MERGE_CUTOFF + RELOCATION_SHARE - 1) > SHARE_TOLERANCE) {
            throw new IllegalStateException("move shares must sum to 1, got " + (MERGE_CUTOFF + RELOCATION_SHARE));
        }
    }

    private final Move transfer;
    private final Move swap = new BiomeSwap();
    private final Move split = new RegionSplit();
    private final Move merge = new RegionMerge();
    private final Move relocation = new RegionRelocation();

    MoveMix(int hexCount) {
        this.transfer = new HexTransfer(hexCount);
    }

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        return pick(random.nextDouble()).attempt(map, random, temperature);
    }

    private Move pick(double draw) {
        if (draw < TRANSFER_SHARE) {
            return transfer;
        }
        if (draw < SWAP_CUTOFF) {
            return swap;
        }
        if (draw < SPLIT_CUTOFF) {
            return split;
        }
        return draw < MERGE_CUTOFF ? merge : relocation;
    }
}
