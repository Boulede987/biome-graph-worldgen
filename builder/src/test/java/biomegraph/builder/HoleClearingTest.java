package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class HoleClearingTest {

    private static final int MAP_RADIUS = 4;
    private static final int NO_BUFFER_RADIUS = 6;
    private static final int SEA_TARGET = 60;
    private static final int HILLS_TARGET = 9;
    private static final int SEA_REGION = 0;
    private static final int HILLS_REGION = 1;
    private static final int WIDE_RADIUS = 3;

    /** One SEA region holds every hex but the centre: radius 1 releases the centre's six neighbours and nothing else. */
    @Test
    void releasesTheClaimedCellsWithinTheRadius() {
        HexLattice lattice = HexLattice.of(MAP_RADIUS);
        Partition partition = seaAroundCentre(lattice);
        int centre = lattice.cellAt(0, 0);

        int released = HoleClearing.clear(partition, 1);

        assertEquals(lattice.neighbours(centre).length, released);
        for (int neighbour : lattice.neighbours(centre)) {
            assertEquals(Partition.UNCLAIMED, partition.regionAt(neighbour));
        }
        assertEquals(1 + released, partition.unclaimedCount());
    }

    @Test
    void aFullMapReleasesNothing() {
        HexLattice lattice = HexLattice.of(MAP_RADIUS);
        Partition partition = seaAroundCentre(lattice);
        partition.assign(lattice.cellAt(0, 0), SEA_REGION);

        assertEquals(0, HoleClearing.clear(partition, WIDE_RADIUS));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void noRegionIsEmptiedOrSplit(long seed) {
        Partition partition = grownSeaAndHills(seed);
        assertTrue(partition.unclaimedCount() > 0, "growth left no hole to clear around");

        HoleClearing.clear(partition, WIDE_RADIUS);

        for (int region = 0; region < partition.regionCount(); region++) {
            assertEquals(1, Regions.count(partition, region), "region " + region + " is empty or split");
        }
    }

    private static Partition seaAroundCentre(HexLattice lattice) {
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);
        RegionPlan plan = new RegionPlan(List.of(Partitions.biomeIndex(graph, TinyGraphs.SEA)), List.of(lattice.cellCount()));
        Partition partition = new Partition(graph, lattice, plan);
        int centre = lattice.cellAt(0, 0);
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (cell != centre) {
                partition.assign(cell, SEA_REGION);
            }
        }
        return partition;
    }

    /** Growth leaves the strip between SEA and HILLS, which may not touch, unclaimed. */
    private static Partition grownSeaAndHills(long seed) {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);
        RegionPlan plan = new RegionPlan(List.of(Partitions.biomeIndex(graph, TinyGraphs.SEA), Partitions.biomeIndex(graph, TinyGraphs.HILLS)),
            List.of(SEA_TARGET, HILLS_TARGET));
        Partition partition = new Partition(graph, lattice, plan);
        partition.assign(lattice.cellAt(0, 0), HILLS_REGION);
        partition.assign(lattice.cellAt(NO_BUFFER_RADIUS, 0), SEA_REGION);
        RegionGrowth.grow(partition, new SplittableRandom(seed));
        return partition;
    }
}
