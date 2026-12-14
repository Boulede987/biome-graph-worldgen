package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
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
    private static final double COPY_FILL = 0.6;
    private static final int ADDED_TARGET = 4;

    private static final BiomeGraph GRAPH = new TinyGraphs()
        .biome(SEA, 100, 500).biome(SHORE, 100, 500).biome(LAND, 100, 500, TinyGraphs.LOOSE, new Requirement(List.of(SHORE)))
        .biome(HILLS, 100, 500)
        .pair(SEA, SHORE).pair(SHORE, LAND).pair(LAND, HILLS).border(SEA).graph();

    @Test
    void countersMatchAFullRecountAfterEveryAssignOrClear() {
        HexGraph graph = HexGraph.of(GRAPH);
        HexLattice lattice = HexLattice.of(RADIUS);
        SplittableRandom random = new SplittableRandom(RANDOM_SEED);
        Partition partition = Partitions.withCopies(graph, lattice, COPY_FILL, random);

        for (int operation = 0; operation < OPERATIONS; operation++) {
            applyRandomOperation(partition, lattice, random);
            assertEquals(Recount.of(partition, lattice), Recount.fromCounters(partition), "after operation " + operation);
        }
    }

    @Test
    void countersMatchAFullRecountAfterRegionsAreAdded() {
        HexGraph graph = HexGraph.of(GRAPH);
        HexLattice lattice = HexLattice.of(RADIUS);
        SplittableRandom random = new SplittableRandom(RANDOM_SEED);
        Partition partition = Partitions.withCopies(graph, lattice, COPY_FILL, random);
        for (int operation = 0; operation < OPERATIONS / 2; operation++) {
            applyRandomOperation(partition, lattice, random);
        }
        int regionsBefore = partition.regionCount();

        int added = partition.addRegion(partition.indexOf(HILLS), ADDED_TARGET);

        assertEquals(regionsBefore, added);
        assertEquals(ADDED_TARGET, partition.target(added));
        for (int operation = 0; operation < OPERATIONS; operation++) {
            applyRandomOperation(partition, lattice, random);
            assertEquals(Recount.of(partition, lattice), Recount.fromCounters(partition), "after operation " + operation);
        }
    }

    @Test
    void regionsPerBiomeCountsAddedRegions() {
        Partition partition = onePerBiome();

        partition.addRegion(partition.indexOf(LAND), ADDED_TARGET);

        assertEquals(2, partition.regionsPerBiome().get(partition.indexOf(LAND)));
        assertEquals(partition.regionCount(), partition.regionsPerBiome().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void addingARegionOfAnUnknownBiomeIsRejected() {
        Partition partition = onePerBiome();

        assertThrows(IllegalArgumentException.class, () -> partition.addRegion(partition.biomeCount(), ADDED_TARGET));
    }

    @Test
    void twoCopiesOfOneBiomeTouchingAreAnIllegalContact() {
        HexGraph graph = HexGraph.of(GRAPH);
        HexLattice lattice = HexLattice.of(RADIUS);
        RegionPlan plan = new RegionPlan(List.of(0, 1, 2, 3, 0), List.of(1, 1, 1, 1, 1));
        Partition partition = new Partition(graph, lattice, plan);
        int centre = lattice.cellAt(0, 0);

        partition.assign(centre, 0);
        partition.assign(lattice.neighbours(centre)[0], 4);

        assertEquals(1, partition.illegalContacts());
        assertEquals(1, partition.biomeContacts(0, 0));
    }

    @Test
    void aRegionTouchingItselfIsNoContact() {
        HexLattice lattice = HexLattice.of(RADIUS);
        Partition partition = onePerBiome();
        int centre = lattice.cellAt(0, 0);

        partition.assign(centre, 0);
        partition.assign(lattice.neighbours(centre)[0], 0);

        assertEquals(0, partition.illegalContacts());
        assertEquals(0, partition.biomeContacts(0, 0));
        assertEquals(1, partition.internalEdges(0));
    }

    @Test
    void assigningAClaimedCellIsRejected() {
        Partition partition = onePerBiome();
        partition.assign(0, 0);

        assertThrows(IllegalStateException.class, () -> partition.assign(0, 1));
    }

    @Test
    void clearingAnUnclaimedCellIsRejected() {
        Partition partition = onePerBiome();

        assertThrows(IllegalStateException.class, () -> partition.clear(0));
    }

    private static Partition onePerBiome() {
        return Partitions.onePerBiome(HexGraph.of(GRAPH), HexLattice.of(RADIUS));
    }

    private static void applyRandomOperation(Partition partition, HexLattice lattice, SplittableRandom random) {
        int cell = random.nextInt(lattice.cellCount());
        if (partition.biomeAt(cell) == Partition.UNCLAIMED) {
            partition.assign(cell, random.nextInt(partition.regionCount()));
        } else {
            partition.clear(cell);
        }
    }
}
