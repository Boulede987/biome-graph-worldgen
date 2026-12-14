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
 * Weighted count of everything still wrong in a partition: unclaimed cells, dead cells, illegal contacts,
 * and per region its size gap, shape excess, thin cells and unmet requirements. Zero means the
 * validator's rules hold, given that regions stay connected. Read from Partition's counters, so a
 * move's delta only re-reads the regions it touches.
 */
public final class DefectCost {

    private static final long UNCLAIMED_WEIGHT = 4;
    private static final long ILLEGAL_CONTACT_WEIGHT = 10;
    private static final long SIZE_GAP_WEIGHT = 2;
    private static final long PERIMETER_EXCESS_WEIGHT = 1;
    private static final long THIN_CELL_WEIGHT = 2;
    private static final long UNMET_REQUIREMENT_WEIGHT = 10;
    // A dead cell forces an illegal contact once claimed, so it weighs as much as one.
    static final long DEAD_CELL_WEIGHT = ILLEGAL_CONTACT_WEIGHT;

    private DefectCost() {
    }

    public static long total(Partition partition) {
        long cost = globalCost(partition);
        for (int region = 0; region < partition.regionCount(); region++) {
            cost += regionCost(partition, region);
        }
        return cost;
    }

    /** Change in {@link #total}, in dead cells and in illegal contacts if the cell held the region; the partition is left as it was. */
    public record Trial(long costChange, int deadCellChange, int illegalContactChange) {
    }

    private static final Trial NO_CHANGE = new Trial(0, 0, 0);

    /** Change in {@link #total} if the cell held the region; the partition is left as it was. */
    public static long delta(Partition partition, int cell, int region) {
        return trial(partition, cell, region).costChange();
    }

    public static Trial trial(Partition partition, int cell, int region) {
        int previous = partition.regionAt(cell);
        if (previous == region) {
            return NO_CHANGE;
        }
        Set<Integer> touched = touchedRegions(partition, cell, previous, region);
        long before = localCost(partition, touched);
        int deadBefore = partition.deadCells();
        int contactsBefore = partition.illegalContacts();
        setRegion(partition, cell, region);
        long after = localCost(partition, touched);
        int deadAfter = partition.deadCells();
        int contactsAfter = partition.illegalContacts();
        setRegion(partition, cell, previous);
        return new Trial(after - before, deadAfter - deadBefore, contactsAfter - contactsBefore);
    }

    private static Set<Integer> touchedRegions(Partition partition, int cell, int previous, int region) {
        Set<Integer> touched = new TreeSet<>();
        touched.add(region);
        if (previous != Partition.UNCLAIMED) {
            touched.add(previous);
        }
        for (int neighbour : partition.lattice().neighbours(cell)) {
            if (partition.regionAt(neighbour) != Partition.UNCLAIMED) {
                touched.add(partition.regionAt(neighbour));
            }
        }
        return touched;
    }

    private static long localCost(Partition partition, Set<Integer> regions) {
        long cost = globalCost(partition);
        for (int region : regions) {
            cost += regionCost(partition, region);
        }
        return cost;
    }

    private static void setRegion(Partition partition, int cell, int region) {
        if (partition.regionAt(cell) != Partition.UNCLAIMED) {
            partition.clear(cell);
        }
        if (region != Partition.UNCLAIMED) {
            partition.assign(cell, region);
        }
    }

    private static long globalCost(Partition partition) {
        return UNCLAIMED_WEIGHT * partition.unclaimedCount() + ILLEGAL_CONTACT_WEIGHT * partition.illegalContacts()
            + DEAD_CELL_WEIGHT * partition.deadCells();
    }

    private static long regionCost(Partition partition, int region) {
        BiomeNode node = partition.graph().graph().node(partition.biome(partition.biomeOf(region)));
        return sizeGapCost(partition, region) + shapeCost(partition, region, node) + requirementCost(partition, region, node);
    }

    private static long sizeGapCost(Partition partition, int region) {
        HexCountRange range = partition.hexCount(region);
        int size = partition.size(region);
        return SIZE_GAP_WEIGHT * (Math.max(0, Math.max(1, range.min()) - size) + Math.max(0, size - range.max()));
    }

    /** An empty region has no outline; its absence is already a size gap. */
    private static long shapeCost(Partition partition, int region, BiomeNode node) {
        int size = partition.size(region);
        if (size == 0) {
            return 0;
        }
        int perimeter = ShapeLimits.perimeter(size, partition.internalEdges(region));
        long cost = PERIMETER_EXCESS_WEIGHT * ShapeLimits.perimeterExcess(node.shape(), size, perimeter);
        if (ShapeLimits.needsNeighbourRule(node.shape(), partition.hexCount(region))) {
            cost += THIN_CELL_WEIGHT * partition.thinCells(region);
        }
        return cost;
    }

    private static long requirementCost(Partition partition, int region, BiomeNode node) {
        long cost = 0;
        for (Requirement requirement : node.requirements()) {
            cost += met(partition, region, requirement) ? 0 : UNMET_REQUIREMENT_WEIGHT;
        }
        return cost;
    }

    private static boolean met(Partition partition, int region, Requirement requirement) {
        for (BiomeId alternative : requirement.alternatives()) {
            if (touches(partition, region, alternative)) {
                return true;
            }
        }
        return false;
    }

    private static boolean touches(Partition partition, int region, BiomeId alternative) {
        return alternative.equals(BiomeGraph.BORDER)
            ? partition.rimCells(region) > 0
            : partition.biomeContacts(region, partition.indexOf(alternative)) > 0;
    }
}
