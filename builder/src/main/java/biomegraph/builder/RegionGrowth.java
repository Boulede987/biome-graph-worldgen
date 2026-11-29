package biomegraph.builder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;

/**
 * Stage 2: regions grow from their seeds, first toward their target size, then toward their
 * maximum while cells stay unclaimed. A region takes only an unclaimed neighbour cell that is deep
 * enough, on the rim only for border biomes, and whose claimed neighbours may all touch it, so
 * growth adds no illegal contact and every region stays in one piece.
 */
public final class RegionGrowth {

    private final Partition partition;
    private final HexLattice lattice;
    private final SplittableRandom random;
    private final List<LinkedHashSet<Integer>> frontiers = new ArrayList<>();

    private RegionGrowth(Partition partition, SplittableRandom random) {
        this.partition = partition;
        this.lattice = partition.lattice();
        this.random = random;
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            frontiers.add(new LinkedHashSet<>());
        }
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (partition.biomeAt(cell) != Partition.UNCLAIMED) {
                addNeighboursToFrontier(cell, partition.biomeAt(cell));
            }
        }
    }

    public static void grow(Partition partition, SplittableRandom random) {
        RegionGrowth growth = new RegionGrowth(partition, random);
        growth.growTo(SizeTargets.of(partition.graph(), partition.lattice().cellCount()));
        growth.growTo(maxima(partition));
    }

    private static int[] maxima(Partition partition) {
        int[] maxima = new int[partition.biomeCount()];
        for (int biome = 0; biome < maxima.length; biome++) {
            maxima[biome] = partition.graph().hexCount(partition.biome(biome)).max();
        }
        return maxima;
    }

    private void growTo(int[] limits) {
        boolean claimed;
        do {
            claimed = claimOne(limits);
        } while (claimed);
    }

    /** The region furthest below its limit, relative to the limit, that can still take a cell takes one. */
    private boolean claimOne(int[] limits) {
        List<Integer> byDeficit = new ArrayList<>();
        for (int biome = 0; biome < limits.length; biome++) {
            if (partition.size(biome) < limits[biome]) {
                byDeficit.add(biome);
            }
        }
        byDeficit.sort(Comparator.comparingDouble((Integer biome) -> (double) partition.size(biome) / limits[biome]).thenComparingInt(biome -> biome));
        for (int biome : byDeficit) {
            int cell = bestCandidate(biome);
            if (cell != Partition.UNCLAIMED) {
                claim(cell, biome);
                return true;
            }
        }
        return false;
    }

    /** Candidate with the most neighbours already in the region, which keeps regions compact; ties at random. */
    private int bestCandidate(int biome) {
        int best = Partition.UNCLAIMED;
        int bestSame = -1;
        int ties = 0;
        for (int cell : frontiers.get(biome)) {
            if (!canTake(cell, biome)) {
                continue;
            }
            int same = neighboursHolding(cell, biome);
            if (same > bestSame) {
                best = cell;
                bestSame = same;
                ties = 1;
            } else if (same == bestSame && random.nextInt(++ties) == 0) {
                best = cell;
            }
        }
        return best;
    }

    private boolean canTake(int cell, int biome) {
        if (!partition.deepEnough(cell, biome) || (lattice.outsideEdgeCount(cell) > 0 && !partition.borderLegal(biome))) {
            return false;
        }
        for (int neighbour : lattice.neighbours(cell)) {
            int other = partition.biomeAt(neighbour);
            if (other != Partition.UNCLAIMED && !partition.legal(biome, other)) {
                return false;
            }
        }
        return true;
    }

    private int neighboursHolding(int cell, int biome) {
        int count = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            count += partition.biomeAt(neighbour) == biome ? 1 : 0;
        }
        return count;
    }

    private void claim(int cell, int biome) {
        partition.assign(cell, biome);
        frontiers.forEach(frontier -> frontier.remove(cell));
        addNeighboursToFrontier(cell, biome);
    }

    private void addNeighboursToFrontier(int cell, int biome) {
        for (int neighbour : lattice.neighbours(cell)) {
            if (partition.biomeAt(neighbour) == Partition.UNCLAIMED) {
                frontiers.get(biome).add(neighbour);
            }
        }
    }
}
