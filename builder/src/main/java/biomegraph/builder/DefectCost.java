package biomegraph.builder;

import java.util.Set;
import java.util.TreeSet;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexCountRange;
import biomegraph.layout.ShapeLimits;

/**
 * Weighted count of everything still wrong in a partition: unclaimed cells, illegal contacts,
 * size gaps, shape excess, thin cells and unmet requirements. Zero means the validator's rules
 * hold, given that regions stay connected. Read from Partition's counters, so a move's delta only
 * re-reads the biomes it touches.
 */
public final class DefectCost {

    private static final long UNCLAIMED_WEIGHT = 4;
    private static final long ILLEGAL_CONTACT_WEIGHT = 10;
    private static final long SIZE_GAP_WEIGHT = 2;
    private static final long PERIMETER_EXCESS_WEIGHT = 1;
    private static final long THIN_CELL_WEIGHT = 2;
    private static final long UNMET_REQUIREMENT_WEIGHT = 10;

    private DefectCost() {
    }

    public static long total(Partition partition) {
        long cost = globalCost(partition);
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            cost += biomeCost(partition, biome);
        }
        return cost;
    }

    /** Change in {@link #total} if the cell held the biome; the partition is left as it was. */
    public static long delta(Partition partition, int cell, int biome) {
        int previous = partition.biomeAt(cell);
        if (previous == biome) {
            return 0;
        }
        Set<Integer> touched = touchedBiomes(partition, cell, previous, biome);
        long before = localCost(partition, touched);
        setBiome(partition, cell, biome);
        long after = localCost(partition, touched);
        setBiome(partition, cell, previous);
        return after - before;
    }

    private static Set<Integer> touchedBiomes(Partition partition, int cell, int previous, int biome) {
        Set<Integer> touched = new TreeSet<>();
        touched.add(biome);
        if (previous != Partition.UNCLAIMED) {
            touched.add(previous);
        }
        for (int neighbour : partition.lattice().neighbours(cell)) {
            if (partition.biomeAt(neighbour) != Partition.UNCLAIMED) {
                touched.add(partition.biomeAt(neighbour));
            }
        }
        return touched;
    }

    private static long localCost(Partition partition, Set<Integer> biomes) {
        long cost = globalCost(partition);
        for (int biome : biomes) {
            cost += biomeCost(partition, biome);
        }
        return cost;
    }

    private static void setBiome(Partition partition, int cell, int biome) {
        if (partition.biomeAt(cell) != Partition.UNCLAIMED) {
            partition.clear(cell);
        }
        if (biome != Partition.UNCLAIMED) {
            partition.assign(cell, biome);
        }
    }

    private static long globalCost(Partition partition) {
        return UNCLAIMED_WEIGHT * partition.unclaimedCount() + ILLEGAL_CONTACT_WEIGHT * partition.illegalContacts();
    }

    private static long biomeCost(Partition partition, int biome) {
        BiomeNode node = partition.graph().graph().node(partition.biome(biome));
        HexCountRange range = partition.graph().hexCount(node.id());
        int size = partition.size(biome);
        long cost = SIZE_GAP_WEIGHT * (Math.max(0, Math.max(1, range.min()) - size) + Math.max(0, size - range.max()));
        if (size == 0) {
            return cost + UNMET_REQUIREMENT_WEIGHT * node.requirements().size();
        }
        int perimeter = ShapeLimits.perimeter(size, partition.internalEdges(biome));
        cost += PERIMETER_EXCESS_WEIGHT * ShapeLimits.perimeterExcess(node.shape(), size, perimeter);
        if (ShapeLimits.needsNeighbourRule(node.shape(), range)) {
            cost += THIN_CELL_WEIGHT * partition.thinCells(biome);
        }
        for (Requirement requirement : node.requirements()) {
            cost += met(partition, biome, requirement) ? 0 : UNMET_REQUIREMENT_WEIGHT;
        }
        return cost;
    }

    private static boolean met(Partition partition, int biome, Requirement requirement) {
        for (BiomeId alternative : requirement.alternatives()) {
            boolean touches = alternative.equals(BiomeGraph.BORDER)
                ? partition.rimCells(biome) > 0
                : partition.contacts(biome, partition.indexOf(alternative)) > 0;
            if (touches) {
                return true;
            }
        }
        return false;
    }
}
