package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class LocalRepairTest {

    private static final int CHAIN_RADIUS = 5;
    private static final int ISLAND_RADIUS = 2;
    private static final long PLACEMENT_STEPS = 10_000;
    private static final long REPAIR_STEPS = 20_000;
    private static final int RANDOM_MOVES = 500;

    /** Radius 2: a SEA ring of 12 around a LAND core of 7 is valid. */
    private static final BiomeGraph ISLAND = new TinyGraphs()
        .biome(SEA, 200, 400).biome(LAND, 100, 300)
        .pair(SEA, LAND).border(SEA).graph();

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void deltaEqualsTheChangeInTotalCost(long seed) {
        Partition partition = grownChain(seed);
        SplittableRandom random = new SplittableRandom(seed);

        for (int move = 0; move < RANDOM_MOVES; move++) {
            int cell = random.nextInt(partition.lattice().cellCount());
            int biome = random.nextInt(partition.biomeCount());
            long before = DefectCost.total(partition);

            long delta = DefectCost.delta(partition, cell, biome);
            setBiome(partition, cell, biome);

            assertEquals(DefectCost.total(partition) - before, delta, "move " + move);
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void repairNeverSplitsARegion(long seed) {
        Partition partition = grownChain(seed);

        LocalRepair.repair(partition, new SplittableRandom(seed), REPAIR_STEPS);

        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            assertEquals(1, Regions.count(partition, biome), partition.biome(biome) + " is split");
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void repairWithCopiesNeverEmptiesOrSplitsARegionAndKeepsTheCountersExact(long seed) {
        HexLattice lattice = HexLattice.of(BuilderFixtures.TRIO_RADIUS);
        SplittableRandom random = new SplittableRandom(seed);
        Partition partition = Partitions.withCopies(HexGraph.of(BuilderFixtures.TRIO), lattice, BuilderFixtures.TRIO_COPY_FILL, random);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        RegionGrowth.grow(partition, random);

        LocalRepair.repair(partition, random, REPAIR_STEPS);

        for (int region = 0; region < partition.regionCount(); region++) {
            assertEquals(1, Regions.count(partition, region), "region " + region + " is empty or split");
        }
        assertEquals(Recount.of(partition, lattice), Recount.fromCounters(partition));
    }

    @Test
    void repairClaimsAPlantedUnclaimedCell() {
        Partition partition = validIsland();
        partition.clear(partition.lattice().cellAt(1, 0));

        boolean repaired = LocalRepair.repair(partition, new SplittableRandom(1), REPAIR_STEPS);

        assertTrue(repaired);
        assertEquals(0, DefectCost.total(partition));
    }

    @Test
    void repairMovesAPlantedRimCellBackToTheBorderBiome() {
        Partition partition = validIsland();
        int rimCell = partition.lattice().cellAt(0, -2);
        setBiome(partition, rimCell, partition.indexOf(LAND));

        boolean repaired = LocalRepair.repair(partition, new SplittableRandom(1), REPAIR_STEPS);

        assertTrue(repaired);
        assertEquals(partition.indexOf(SEA), partition.biomeAt(rimCell));
    }

    @Test
    void aValidLayoutCostsNothing() {
        assertEquals(0, DefectCost.total(validIsland()));
    }

    private static Partition grownChain(long seed) {
        Partition partition = Partitions.onePerBiome(HexGraph.of(BuilderFixtures.CHAIN), HexLattice.of(CHAIN_RADIUS));
        SplittableRandom random = new SplittableRandom(seed);
        SeedPlacement.place(partition, random, PLACEMENT_STEPS);
        RegionGrowth.grow(partition, random);
        return partition;
    }

    private static Partition validIsland() {
        HexLattice lattice = HexLattice.of(ISLAND_RADIUS);
        Partition partition = Partitions.onePerBiome(HexGraph.of(ISLAND), lattice);
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            partition.assign(cell, partition.indexOf(lattice.outsideEdgeCount(cell) > 0 ? SEA : LAND));
        }
        return partition;
    }

    private static void setBiome(Partition partition, int cell, int biome) {
        if (partition.biomeAt(cell) != Partition.UNCLAIMED) {
            partition.clear(cell);
        }
        partition.assign(cell, biome);
    }
}
