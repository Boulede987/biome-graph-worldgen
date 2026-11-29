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
        int current = partition.biomeAt(cell);
        if (current != Partition.UNCLAIMED && !removable(cell, current)) {
            return 0;
        }
        int bestBiome = Partition.UNCLAIMED;
        long bestDelta = Long.MAX_VALUE;
        for (int neighbour : lattice.neighbours(cell)) {
            int candidate = partition.biomeAt(neighbour);
            if (candidate == Partition.UNCLAIMED || candidate == current || !partition.deepEnough(cell, candidate)) {
                continue;
            }
            long delta = DefectCost.delta(partition, cell, candidate);
            if (delta < bestDelta || (delta == bestDelta && random.nextBoolean())) {
                bestBiome = candidate;
                bestDelta = delta;
            }
        }
        if (bestBiome == Partition.UNCLAIMED || !accepted(bestDelta, temperature)) {
            return 0;
        }
        if (current != Partition.UNCLAIMED) {
            partition.clear(cell);
        }
        partition.assign(cell, bestBiome);
        return bestDelta;
    }

    private boolean accepted(long delta, double temperature) {
        return delta <= 0 || random.nextDouble() < Math.exp(-delta / temperature);
    }

    /** The cell can leave its region: the region keeps another cell and stays in one piece. */
    private boolean removable(int cell, int biome) {
        if (partition.size(biome) <= 1) {
            return false;
        }
        int start = Partition.UNCLAIMED;
        int sameNeighbours = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            if (partition.biomeAt(neighbour) == biome) {
                start = neighbour;
                sameNeighbours++;
            }
        }
        return sameNeighbours <= 1 || reachableWithout(cell, biome, start) == partition.size(biome) - 1;
    }

    private int reachableWithout(int removed, int biome, int start) {
        boolean[] seen = new boolean[lattice.cellCount()];
        seen[removed] = true;
        seen[start] = true;
        Deque<Integer> frontier = new ArrayDeque<>();
        frontier.add(start);
        int reached = 1;
        while (!frontier.isEmpty()) {
            for (int neighbour : lattice.neighbours(frontier.removeFirst())) {
                if (!seen[neighbour] && partition.biomeAt(neighbour) == biome) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                    reached++;
                }
            }
        }
        return reached;
    }
}
