package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;

/**
 * Stage 3: simulated annealing over single-cell moves. A move gives an unclaimed or boundary cell
 * to a neighbouring region; it never empties a region and never cuts one in two, so presence and
 * connectivity hold throughout and the cost only has to drive the other rules to zero.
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
        if (current != Partition.UNCLAIMED && !removable(cell, current)) {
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

    /** Cheapest neighbouring region the cell could join; ties at random; region UNCLAIMED when none. */
    private Move bestMove(int cell, int current) {
        Move best = new Move(Partition.UNCLAIMED, Long.MAX_VALUE);
        for (int neighbour : lattice.neighbours(cell)) {
            int candidate = partition.regionAt(neighbour);
            if (isCandidate(cell, current, candidate)) {
                best = better(best, new Move(candidate, DefectCost.delta(partition, cell, candidate)));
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

    /** The cell can leave its region: the region keeps another cell and stays in one piece. */
    private boolean removable(int cell, int region) {
        if (partition.size(region) <= 1) {
            return false;
        }
        int start = Partition.UNCLAIMED;
        int sameNeighbours = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            if (partition.regionAt(neighbour) == region) {
                start = neighbour;
                sameNeighbours++;
            }
        }
        return sameNeighbours <= 1 || reachableWithout(cell, region, start) == partition.size(region) - 1;
    }

    private int reachableWithout(int removed, int region, int start) {
        boolean[] seen = new boolean[lattice.cellCount()];
        seen[removed] = true;
        seen[start] = true;
        Deque<Integer> frontier = new ArrayDeque<>();
        frontier.add(start);
        int reached = 1;
        while (!frontier.isEmpty()) {
            for (int neighbour : lattice.neighbours(frontier.removeFirst())) {
                if (!seen[neighbour] && partition.regionAt(neighbour) == region) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                    reached++;
                }
            }
        }
        return reached;
    }
}
