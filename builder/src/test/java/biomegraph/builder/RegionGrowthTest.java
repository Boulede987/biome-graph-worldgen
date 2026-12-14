package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class RegionGrowthTest {

    private static final int RADIUS = 5;
    private static final long PLACEMENT_STEPS = 10_000;
    private static final int SECOND_COPY_OF_BIOME_ZERO = 3;
    private static final int NO_BUFFER_RADIUS = 6;
    private static final int SEA_TARGET = 60;
    private static final int HILLS_TARGET = 9;
    private static final int SEA_REGION = 0;
    private static final int HILLS_REGION = 1;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void growthAddsNoIllegalContactAndKeepsRegionsWhole(long seed) {
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);
        Partition partition = Partitions.onePerBiome(graph, HexLattice.of(RADIUS));
        SplittableRandom random = new SplittableRandom(seed);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        int illegalBefore = partition.illegalContacts();

        RegionGrowth.grow(partition, random);

        assertEquals(illegalBefore, partition.illegalContacts());
        assertRegionsWhole(partition);
        for (int region = 0; region < partition.regionCount(); region++) {
            assertTrue(partition.size(region) <= partition.hexCount(region).max(), "region " + region + " above its maximum");
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void copiesOfOneBiomeNeverTouch(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Partition partition = Partitions.withCopies(HexGraph.of(BuilderFixtures.TRIO), HexLattice.of(BuilderFixtures.TRIO_RADIUS),
            BuilderFixtures.TRIO_COPY_FILL, random);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);

        RegionGrowth.grow(partition, random);

        assertNoCopiesTouch(partition);
        assertRegionsWhole(partition);
    }

    @Test
    void touchingCopiesAreDetected() {
        HexGraph graph = HexGraph.of(BuilderFixtures.TRIO);
        HexLattice lattice = HexLattice.of(BuilderFixtures.TRIO_RADIUS);
        Partition partition = new Partition(graph, lattice, new RegionPlan(List.of(0, 1, 2, 0), List.of(1, 1, 1, 1)));
        int centre = lattice.cellAt(0, 0);
        int neighbour = lattice.neighbours(centre)[0];
        partition.assign(centre, 0);
        partition.assign(neighbour, SECOND_COPY_OF_BIOME_ZERO);

        assertTrue(touchingCopies(partition, centre, neighbour));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void growthClaimsCellsBeyondTheSeeds(long seed) {
        Partition partition = Partitions.onePerBiome(HexGraph.of(BuilderFixtures.CHAIN), HexLattice.of(RADIUS));
        SplittableRandom random = new SplittableRandom(seed);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        int unclaimedBefore = partition.unclaimedCount();

        RegionGrowth.grow(partition, random);

        assertTrue(partition.unclaimedCount() < unclaimedBefore);
    }

    /** SEA and HILLS may not touch and share no buffer biome: growing them toward each other must leave room for SHORE and LAND. */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void growthLeavesNoHexThatNoBiomeMayFill(long seed) {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);
        RegionPlan plan = new RegionPlan(List.of(Partitions.biomeIndex(graph, TinyGraphs.SEA), Partitions.biomeIndex(graph, TinyGraphs.HILLS)),
            List.of(SEA_TARGET, HILLS_TARGET));
        Partition partition = new Partition(graph, lattice, plan);
        partition.assign(lattice.cellAt(0, 0), HILLS_REGION);
        partition.assign(lattice.cellAt(NO_BUFFER_RADIUS, 0), SEA_REGION);

        RegionGrowth.grow(partition, new SplittableRandom(seed));

        assertEquals(0, partition.deadCells());
        assertEquals(0, partition.illegalContacts());
    }

    private static void assertNoCopiesTouch(Partition partition) {
        HexLattice lattice = partition.lattice();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            for (int neighbour : lattice.neighbours(cell)) {
                assertFalse(touchingCopies(partition, cell, neighbour), "cells " + cell + " and " + neighbour + " hold two copies of one biome");
            }
        }
    }

    private static void assertRegionsWhole(Partition partition) {
        for (int region = 0; region < partition.regionCount(); region++) {
            assertEquals(1, Regions.count(partition, region), "region " + region + " is empty or split");
        }
    }

    private static boolean touchingCopies(Partition partition, int cell, int neighbour) {
        int region = partition.regionAt(cell);
        int otherRegion = partition.regionAt(neighbour);
        return region != Partition.UNCLAIMED && otherRegion != Partition.UNCLAIMED && region != otherRegion
            && partition.biomeOf(region) == partition.biomeOf(otherRegion);
    }
}
