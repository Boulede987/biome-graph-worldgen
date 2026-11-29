package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class RegionGrowthTest {

    private static final int RADIUS = 5;
    private static final long PLACEMENT_STEPS = 10_000;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void growthAddsNoIllegalContactAndKeepsRegionsWhole(long seed) {
        HexGraph graph = HexGraph.of(SeedPlacementTest.CHAIN);
        Partition partition = new Partition(graph, HexLattice.of(RADIUS));
        SplittableRandom random = new SplittableRandom(seed);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        int illegalBefore = partition.illegalContacts();

        RegionGrowth.grow(partition, random);

        assertEquals(illegalBefore, partition.illegalContacts());
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            assertEquals(1, Regions.count(partition, biome), partition.biome(biome) + " is split");
            assertTrue(partition.size(biome) <= graph.hexCount(partition.biome(biome)).max(), partition.biome(biome) + " above its maximum");
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void growthClaimsCellsBeyondTheSeeds(long seed) {
        Partition partition = new Partition(HexGraph.of(SeedPlacementTest.CHAIN), HexLattice.of(RADIUS));
        SplittableRandom random = new SplittableRandom(seed);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        int unclaimedBefore = partition.unclaimedCount();

        RegionGrowth.grow(partition, random);

        assertTrue(partition.unclaimedCount() < unclaimedBefore);
    }
}
