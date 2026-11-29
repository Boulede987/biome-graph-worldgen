package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class PartitionTest {

    private static final int RADIUS = 3;
    private static final int OPERATIONS = 2_000;
    private static final long RANDOM_SEED = 11;

    private static final BiomeGraph GRAPH = new TinyGraphs()
        .biome(SEA, 100, 500).biome(SHORE, 100, 500).biome(LAND, 100, 500, TinyGraphs.LOOSE, new Requirement(java.util.List.of(SHORE)))
        .biome(HILLS, 100, 500)
        .pair(SEA, SHORE).pair(SHORE, LAND).pair(LAND, HILLS).border(SEA).graph();

    @Test
    void countersMatchAFullRecountAfterEveryAssignOrClear() {
        HexGraph graph = HexGraph.of(GRAPH);
        HexLattice lattice = HexLattice.of(RADIUS);
        Partition partition = new Partition(graph, lattice);
        SplittableRandom random = new SplittableRandom(RANDOM_SEED);

        for (int operation = 0; operation < OPERATIONS; operation++) {
            applyRandomOperation(partition, lattice, random);
            assertEquals(Recount.of(partition, lattice), Recount.fromCounters(partition), "after operation " + operation);
        }
    }

    @Test
    void assigningAClaimedCellIsRejected() {
        Partition partition = new Partition(HexGraph.of(GRAPH), HexLattice.of(RADIUS));
        partition.assign(0, 0);

        assertThrows(IllegalStateException.class, () -> partition.assign(0, 1));
    }

    @Test
    void clearingAnUnclaimedCellIsRejected() {
        Partition partition = new Partition(HexGraph.of(GRAPH), HexLattice.of(RADIUS));

        assertThrows(IllegalStateException.class, () -> partition.clear(0));
    }

    private static void applyRandomOperation(Partition partition, HexLattice lattice, SplittableRandom random) {
        int cell = random.nextInt(lattice.cellCount());
        if (partition.biomeAt(cell) == Partition.UNCLAIMED) {
            partition.assign(cell, random.nextInt(partition.biomeCount()));
        } else {
            partition.clear(cell);
        }
    }
}
