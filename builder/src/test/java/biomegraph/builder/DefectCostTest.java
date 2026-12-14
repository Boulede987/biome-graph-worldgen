package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class DefectCostTest {

    private static final int RADIUS = 6;
    private static final HexGraph GRAPH = HexGraph.of(BuilderFixtures.CHAIN);
    private static final int SEA_REGION = 0;
    private static final int HILLS_REGION = 1;

    private final HexLattice lattice = HexLattice.of(RADIUS);
    private final int seaCell = lattice.cellAt(1, 0);
    /** Two steps from the SEA cell: the centre between them has no legal filler. */
    private final int nearHillsCell = lattice.cellAt(-1, 0);
    /** Three steps from the SEA cell, deep enough that every neighbour may still hold LAND. */
    private final int farHillsCell = lattice.cellAt(-2, 0);

    /** Same regions, same sizes, no contacts: the only difference is the hex between SEA and HILLS. */
    @Test
    void aHexNoBiomeMayFillCostsTheDeadCellWeight() {
        Partition killing = seaAndHills(nearHillsCell);
        Partition harmless = seaAndHills(farHillsCell);

        assertEquals(1, killing.deadCells());
        assertEquals(0, harmless.deadCells());
        assertEquals(DefectCost.DEAD_CELL_WEIGHT, DefectCost.total(killing) - DefectCost.total(harmless));
    }

    private Partition seaAndHills(int hillsCell) {
        RegionPlan plan = new RegionPlan(List.of(Partitions.biomeIndex(GRAPH, TinyGraphs.SEA), Partitions.biomeIndex(GRAPH, TinyGraphs.HILLS)), List.of(1, 1));
        Partition partition = new Partition(GRAPH, lattice, plan);
        partition.assign(seaCell, SEA_REGION);
        partition.assign(hillsCell, HILLS_REGION);
        return partition;
    }
}
