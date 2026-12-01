package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.TRIO;
import static biomegraph.builder.BuilderFixtures.TRIO_COPY_FILL;
import static biomegraph.builder.BuilderFixtures.TRIO_RADIUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class SeedPlacementTest {

    private static final int RADIUS = 5;
    private static final long STEPS = 10_000;
    // Placement-independent floor: one hex row of another biome must fit between two copies.
    private static final int MIN_COPY_SEED_DISTANCE = 2;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void placesOneSeedPerBiomeWithoutConflicts(long seed) {
        Partition partition = Partitions.onePerBiome(HexGraph.of(CHAIN), HexLattice.of(RADIUS));

        int conflicts = SeedPlacement.place(partition, new SplittableRandom(seed), STEPS);

        assertEquals(0, conflicts);
        assertOneSeedPerRegion(partition);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void placesOneSeedPerRegionWithoutConflictsWhenCopiesAreDrawn(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Partition partition = Partitions.withCopies(HexGraph.of(TRIO), HexLattice.of(TRIO_RADIUS), TRIO_COPY_FILL, random);
        assertTrue(partition.regionCount() > partition.biomeCount(), "no copy drawn");

        int conflicts = SeedPlacement.place(partition, random, STEPS);

        assertEquals(0, conflicts);
        assertOneSeedPerRegion(partition);
        assertCopiesLeaveRoomForABuffer(partition);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void seedsRespectDepthAndKeepNonBorderBiomesOffTheRim(long seed) {
        Partition partition = Partitions.onePerBiome(HexGraph.of(CHAIN), HexLattice.of(RADIUS));

        SeedPlacement.place(partition, new SplittableRandom(seed), STEPS);

        for (int cell = 0; cell < partition.lattice().cellCount(); cell++) {
            assertSeedPlacementLegal(partition, cell);
        }
    }

    private static void assertOneSeedPerRegion(Partition partition) {
        for (int region = 0; region < partition.regionCount(); region++) {
            assertEquals(1, partition.size(region), "region " + region);
        }
    }

    private static void assertCopiesLeaveRoomForABuffer(Partition partition) {
        HexLattice lattice = partition.lattice();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            for (int other = cell + 1; other < lattice.cellCount(); other++) {
                assertPairKeepsCopyBuffer(partition, cell, other);
            }
        }
    }

    private static void assertPairKeepsCopyBuffer(Partition partition, int cell, int other) {
        if (partition.regionAt(cell) == Partition.UNCLAIMED || partition.regionAt(other) == Partition.UNCLAIMED
            || partition.biomeAt(cell) != partition.biomeAt(other)) {
            return;
        }
        assertTrue(partition.lattice().distance(cell, other) > MIN_COPY_SEED_DISTANCE, "copies seeded at cells " + cell + " and " + other);
    }

    private static void assertSeedPlacementLegal(Partition partition, int cell) {
        int biome = partition.biomeAt(cell);
        if (biome == Partition.UNCLAIMED) {
            return;
        }
        assertTrue(partition.deepEnough(cell, biome), partition.biome(biome) + " at cell " + cell);
        assertTrue(partition.borderLegal(biome) || partition.lattice().outsideEdgeCount(cell) == 0, partition.biome(biome) + " on the rim");
    }
}
