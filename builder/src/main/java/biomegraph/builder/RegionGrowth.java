package biomegraph.builder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.IntUnaryOperator;

import biomegraph.hex.HexLattice;

/**
 * Stage 2: regions grow from their seeds, first toward their target size, then toward their
 * biome's maximum while cells stay unclaimed. A region takes only an unclaimed neighbour cell that
 * is deep enough, on the rim only for border biomes, and whose claimed neighbours may all touch it
 * (no forbidden biome pair, no other copy of its biome), so growth adds no illegal contact and
 * every region stays in one piece. It also refuses a cell whose claim would leave an unclaimed
 * neighbour that no biome could fill: such strips are what failed builds end with.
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
        for (int region = 0; region < partition.regionCount(); region++) {
            frontiers.add(new LinkedHashSet<>());
        }
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (partition.regionAt(cell) != Partition.UNCLAIMED) {
                addNeighboursToFrontier(cell, partition.regionAt(cell));
            }
        }
    }

    public static void grow(Partition partition, SplittableRandom random) {
        grow(partition, random, 0);
    }

    /** Grows only the regions from firstRegion on; earlier ones keep their cells and take none. */
    public static void grow(Partition partition, SplittableRandom random, int firstRegion) {
        RegionGrowth growth = new RegionGrowth(partition, random);
        growth.growTo(limits(partition, firstRegion, partition::target));
        growth.growTo(limits(partition, firstRegion, region -> partition.hexCount(region).max()));
    }

    /** Regions before firstRegion get a limit of 0, so they never count as below it. */
    private static int[] limits(Partition partition, int firstRegion, IntUnaryOperator limitOf) {
        int[] limits = new int[partition.regionCount()];
        for (int region = firstRegion; region < limits.length; region++) {
            limits[region] = limitOf.applyAsInt(region);
        }
        return limits;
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
        for (int region = 0; region < limits.length; region++) {
            if (partition.size(region) < limits[region]) {
                byDeficit.add(region);
            }
        }
        byDeficit.sort(Comparator.comparingDouble((Integer region) -> fillRatio(region, limits)).thenComparingInt(region -> region));
        for (int region : byDeficit) {
            int cell = bestCandidate(region);
            if (cell != Partition.UNCLAIMED) {
                claim(cell, region);
                return true;
            }
        }
        return false;
    }

    private double fillRatio(int region, int[] limits) {
        return (double) partition.size(region) / limits[region];
    }

    /** Candidate with the most neighbours already in the region, which keeps regions compact; ties at random. */
    private int bestCandidate(int region) {
        int best = Partition.UNCLAIMED;
        int bestNeighbours = -1;
        int ties = 0;
        for (int cell : frontiers.get(region)) {
            if (!canTake(cell, region)) {
                continue;
            }
            int neighboursInRegion = neighboursHolding(cell, region);
            if (neighboursInRegion > bestNeighbours) {
                best = cell;
                bestNeighbours = neighboursInRegion;
                ties = 1;
            } else if (neighboursInRegion == bestNeighbours && random.nextInt(++ties) == 0) {
                best = cell;
            }
        }
        return best;
    }

    private boolean canTake(int cell, int region) {
        int biome = partition.biomeOf(region);
        if (!partition.deepEnough(cell, biome) || (lattice.outsideEdgeCount(cell) > 0 && !partition.borderLegal(biome))) {
            return false;
        }
        for (int neighbour : lattice.neighbours(cell)) {
            int other = partition.regionAt(neighbour);
            if (other != Partition.UNCLAIMED && !partition.compatible(region, other)) {
                return false;
            }
        }
        return !partition.wouldKillNeighbour(cell, region);
    }

    private int neighboursHolding(int cell, int region) {
        int count = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            count += partition.regionAt(neighbour) == region ? 1 : 0;
        }
        return count;
    }

    private void claim(int cell, int region) {
        partition.assign(cell, region);
        frontiers.forEach(frontier -> frontier.remove(cell));
        addNeighboursToFrontier(cell, region);
    }

    private void addNeighboursToFrontier(int cell, int region) {
        for (int neighbour : lattice.neighbours(cell)) {
            if (partition.regionAt(neighbour) == Partition.UNCLAIMED) {
                frontiers.get(region).add(neighbour);
            }
        }
    }
}
