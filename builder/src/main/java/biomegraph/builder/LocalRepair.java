package biomegraph.builder;

import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;

/**
 * Stage 3: simulated annealing over single-cell moves. A move gives an unclaimed or boundary cell
 * to a neighbouring region; it never empties a region and never cuts one in two, so presence and
 * connectivity hold throughout and the cost only has to drive the other rules to zero. A move that
 * would add an illegal contact, or leave more cells no biome could fill, is never made.
 */
public final class LocalRepair {

    private static final double START_TEMPERATURE = 2.0;
    private static final double END_TEMPERATURE = 0.05;

    private final Partition partition;
    private final HexLattice lattice;
    private final SplittableRandom random;

    private LocalRepair(Partition partition, SplittableRandom random) {
        this.partition = partition;
        this.lattice = partition.lattice();
        this.random = random;
    }

    /** Runs until the cost is zero or the steps run out; true when the cost reached zero. */
    public static boolean repair(Partition partition, SplittableRandom random, long steps) {
        LocalRepair repair = new LocalRepair(partition, random);
        long cost = DefectCost.total(partition);
        for (long step = 0; step < steps && cost > 0 && !Thread.currentThread().isInterrupted(); step++) {
            cost += repair.tryMove(temperature(step, steps));
        }
        return cost == 0;
    }

    private static double temperature(long step, long steps) {
        double progress = (double) step / steps;
        return START_TEMPERATURE * Math.pow(END_TEMPERATURE / START_TEMPERATURE, progress);
    }

    /** Picks a random cell and its best move; applies it if annealing accepts; returns the cost change. */
    private long tryMove(double temperature) {
        int cell = random.nextInt(lattice.cellCount());
        int current = partition.regionAt(cell);
        if (current != Partition.UNCLAIMED && !RegionConnectivity.removable(partition, cell)) {
            return 0;
        }
        Move best = bestMove(cell, current);
        if (best.region() == Partition.UNCLAIMED || !accepted(best.delta(), temperature)) {
            return 0;
        }
        if (current != Partition.UNCLAIMED) {
            partition.clear(cell);
        }
        partition.assign(cell, best.region());
        return best.delta();
    }

    private record Move(int region, long delta) {
    }

    /**
     * Cheapest neighbouring region the cell could join without adding an illegal contact or leaving
     * more cells no biome could fill; ties at random; region UNCLAIMED when none.
     */
    private Move bestMove(int cell, int current) {
        Move best = new Move(Partition.UNCLAIMED, Long.MAX_VALUE);
        for (int neighbour : lattice.neighbours(cell)) {
            int candidate = partition.regionAt(neighbour);
            if (isCandidate(cell, current, candidate)) {
                DefectCost.Trial trial = DefectCost.trial(partition, cell, candidate);
                if (trial.deadCellChange() <= 0 && trial.illegalContactChange() <= 0) {
                    best = better(best, new Move(candidate, trial.costChange()));
                }
            }
        }
        return best;
    }

    private boolean isCandidate(int cell, int current, int candidate) {
        return candidate != Partition.UNCLAIMED && candidate != current && partition.deepEnough(cell, partition.biomeOf(candidate));
    }

    private Move better(Move best, Move challenger) {
        boolean wins = challenger.delta() < best.delta() || (challenger.delta() == best.delta() && random.nextBoolean());
        return wins ? challenger : best;
    }

    private boolean accepted(long delta, double temperature) {
        return delta <= 0 || random.nextDouble() < Math.exp(-delta / temperature);
    }
}
