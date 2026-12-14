package biomegraph.builder;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;

/**
 * Stage 3b: each hole repair leaves gets one new region, seeded at its deepest cell that has a
 * usable biome, then the new regions grow; repeated while regions are added. A region is added
 * only if the regions' minima still fit the map, which bounds the passes. The biome is one whose
 * minimum fits the hole, then the smallest minimum, then the most hole cells legal; a region too
 * small for its minimum is left for repair to enlarge.
 */
public final class HoleFilling {

    private HoleFilling() {
    }

    /** Returns the number of regions added. */
    public static int fill(Partition partition, SplittableRandom random) {
        int added = 0;
        int addedThisPass;
        do {
            int firstNew = partition.regionCount();
            addedThisPass = pass(partition, random);
            RegionGrowth.grow(partition, random, firstNew);
            added += addedThisPass;
        } while (addedThisPass > 0);
        return added;
    }

    private static int pass(Partition partition, SplittableRandom random) {
        int added = 0;
        for (List<Integer> hole : UnclaimedPatches.of(partition)) {
            added += seedRegion(partition, hole, random) ? 1 : 0;
        }
        return added;
    }

    /** Tries the hole's cells deepest first (lowest index on ties, for determinism); seeds at the first with a usable biome. */
    private static boolean seedRegion(Partition partition, List<Integer> hole, SplittableRandom random) {
        HexLattice lattice = partition.lattice();
        List<Integer> deepestFirst = hole.stream()
            .sorted(Comparator.comparingInt((Integer cell) -> -lattice.distanceFromOutside(cell)).thenComparingInt(cell -> cell))
            .toList();
        for (int cell : deepestFirst) {
            if (seedAt(partition, cell, hole, random)) {
                return true;
            }
        }
        return false;
    }

    private static boolean seedAt(Partition partition, int cell, List<Integer> hole, SplittableRandom random) {
        int biome = pickBiome(partition, cell, hole, random);
        if (biome == Partition.UNCLAIMED) {
            return false;
        }
        int target = Math.min(hole.size(), partition.graph().hexCount(partition.biome(biome)).max());
        int region = partition.addRegion(biome, target);
        partition.assign(cell, region);
        return true;
    }

    /** One candidate biome for a new region, compared by fit, then smaller minimum, then hole cells legal. */
    private record Choice(int biome, boolean minimumFits, int minimum, long legalCells) {

        static final Comparator<Choice> PREFERENCE = Comparator.comparing(Choice::minimumFits)
            .thenComparing(Comparator.comparingInt(Choice::minimum).reversed())
            .thenComparingLong(Choice::legalCells);
    }

    /**
     * Among the cell's fillers that no neighbouring region already holds (a second copy may not touch
     * it), that kill no neighbour, and whose minimum fits the cells the regions' minima leave spare;
     * ties at random. Returns UNCLAIMED when none qualifies.
     */
    private static int pickBiome(Partition partition, int cell, List<Integer> hole, SplittableRandom random) {
        int spare = partition.lattice().cellCount() - minimaOfAllRegions(partition);
        List<Choice> choices = new ArrayList<>();
        BitSet fillers = partition.fillers(cell);
        for (int biome = fillers.nextSetBit(0); biome >= 0; biome = fillers.nextSetBit(biome + 1)) {
            int minimum = minimum(partition, biome);
            if (minimum <= spare && usable(partition, cell, biome)) {
                choices.add(new Choice(biome, minimum <= hole.size(), minimum, legalCells(partition, biome, hole)));
            }
        }
        if (choices.isEmpty()) {
            return Partition.UNCLAIMED;
        }
        Choice best = choices.stream().max(Choice.PREFERENCE).orElseThrow();
        List<Choice> tied = choices.stream().filter(choice -> Choice.PREFERENCE.compare(choice, best) == 0).toList();
        return tied.get(random.nextInt(tied.size())).biome();
    }

    private static boolean usable(Partition partition, int cell, int biome) {
        for (int neighbour : partition.lattice().neighbours(cell)) {
            if (partition.biomeAt(neighbour) == biome) {
                return false;
            }
        }
        return !partition.wouldBiomeKillNeighbour(cell, biome);
    }

    /** Smallest size a region of the biome may have; a range starting at 0 still needs its one seed cell. */
    private static int minimum(Partition partition, int biome) {
        return Math.max(1, partition.graph().hexCount(partition.biome(biome)).min());
    }

    private static int minimaOfAllRegions(Partition partition) {
        int sum = 0;
        for (int region = 0; region < partition.regionCount(); region++) {
            sum += minimum(partition, partition.biomeOf(region));
        }
        return sum;
    }

    private static long legalCells(Partition partition, int biome, List<Integer> hole) {
        return hole.stream().filter(cell -> partition.fillers(cell).get(biome)).count();
    }
}
