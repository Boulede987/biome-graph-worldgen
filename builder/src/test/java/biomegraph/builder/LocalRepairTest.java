package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class LocalRepairTest {

    private static final int CHAIN_RADIUS = 5;
    private static final int ISLAND_RADIUS = 2;
    private static final long PLACEMENT_STEPS = 10_000;
    private static final long REPAIR_STEPS = 20_000;
    private static final int RANDOM_MOVES = 500;
    private static final int NO_BUFFER_RADIUS = 6;
    private static final int SEA_TARGET = 60;
    private static final int HILLS_TARGET = 9;
    private static final int SEA_REGION = 0;
    private static final int HILLS_REGION = 1;
    private static final long CONTESTED_RIM_STEPS = 60;
    private static final int CONTESTED_SEA_REGION = 0;
    private static final int CONTESTED_LAND_REGION = 1;

    /** SEA and LAND may not touch; SHORE, the only buffer, may not reach the rim; LAND needs the rim. */
    private static final BiomeGraph CONTESTED_RIM = new TinyGraphs()
        .biome(SEA, 100, 1000).biome(SHORE, 100, 1000)
        .biome(LAND, 100, 1000, TinyGraphs.LOOSE, new Requirement(List.of(BiomeGraph.BORDER)))
        .pair(SEA, SHORE).pair(SHORE, LAND).border(SEA, LAND).graph();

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

    /**
     * LAND needs the rim, and the cheapest way there is a rim cell beside a rim hex only SEA may fill
     * (SHORE, the buffer, stays inland): taking it pays the requirement but kills that hex. Runs of
     * every length, since later moves may revive the hex and hide the kill.
     */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void repairNeverLeavesMoreHexesThatNoBiomeMayFill(long seed) {
        for (long steps = 1; steps <= CONTESTED_RIM_STEPS; steps++) {
            Partition partition = landBesideAContestedRim();
            int deadBefore = partition.deadCells();

            LocalRepair.repair(partition, new SplittableRandom(seed), steps);

            assertTrue(partition.deadCells() <= deadBefore, partition.deadCells() + " dead cells after " + steps + " steps, " + deadBefore + " before");
        }
    }

    /**
     * The centre hex, ringed by five SEA cells and one HILLS cell, is dead and its claim kills no other
     * hex: SEA taking it pays for itself (unclaimed and dead weights outweigh one more contact).
     */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void repairNeverAddsAnIllegalContact(long seed) {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        Partition partition = seaAndHills(lattice);
        int[] ring = lattice.neighbours(lattice.cellAt(0, 0));
        partition.assign(ring[0], HILLS_REGION);
        for (int side = 1; side < ring.length; side++) {
            partition.assign(ring[side], SEA_REGION);
        }
        int contactsBefore = partition.illegalContacts();

        LocalRepair.repair(partition, new SplittableRandom(seed), REPAIR_STEPS);

        assertTrue(partition.illegalContacts() <= contactsBefore, partition.illegalContacts() + " illegal contacts after repair, " + contactsBefore + " before");
    }

    @Test
    void aMoveThatAddsAnIllegalContactIsCountedInTheTrial() {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        Partition partition = seaAndHills(lattice);
        partition.assign(lattice.cellAt(1, 0), SEA_REGION);
        partition.assign(lattice.cellAt(-1, 0), HILLS_REGION);

        DefectCost.Trial trial = DefectCost.trial(partition, lattice.cellAt(0, 0), HILLS_REGION);

        assertEquals(1, trial.illegalContactChange());
    }

    @Test
    void aMoveThatKillsAHexIsCountedInTheTrial() {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        Partition partition = seaAndHills(lattice);
        partition.assign(lattice.cellAt(1, 0), SEA_REGION);
        partition.assign(lattice.cellAt(-2, 0), HILLS_REGION);

        DefectCost.Trial trial = DefectCost.trial(partition, lattice.cellAt(-1, 0), HILLS_REGION);

        assertEquals(1, trial.deadCellChange());
        assertEquals(DefectCost.delta(partition, lattice.cellAt(-1, 0), HILLS_REGION), trial.costChange());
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

    /** A SEA rim cell, the rim hex beside it, the next rim cell, and an inland LAND cell beside that one only. */
    private static Partition landBesideAContestedRim() {
        HexLattice lattice = HexLattice.of(ISLAND_RADIUS);
        HexGraph graph = HexGraph.of(CONTESTED_RIM);
        Partition partition = new Partition(graph, lattice, new RegionPlan(
            List.of(Partitions.biomeIndex(graph, SEA), Partitions.biomeIndex(graph, LAND)), List.of(1, 1)));
        for (int seaCell = 0; seaCell < lattice.cellCount(); seaCell++) {
            for (int contested : rimNeighbours(lattice, seaCell)) {
                for (int landTarget : rimNeighbours(lattice, contested)) {
                    int landCell = inlandNeighbourAwayFrom(lattice, landTarget, seaCell, contested);
                    if (landTarget != seaCell && !adjacent(lattice, landTarget, seaCell) && landCell >= 0) {
                        partition.assign(seaCell, CONTESTED_SEA_REGION);
                        partition.assign(landCell, CONTESTED_LAND_REGION);
                        return partition;
                    }
                }
            }
        }
        throw new IllegalStateException("no contested rim layout at radius " + ISLAND_RADIUS);
    }

    private static List<Integer> rimNeighbours(HexLattice lattice, int cell) {
        if (lattice.outsideEdgeCount(cell) == 0) {
            return List.of();
        }
        return Arrays.stream(lattice.neighbours(cell)).filter(neighbour -> lattice.outsideEdgeCount(neighbour) > 0).boxed().toList();
    }

    /** An inland neighbour of the cell adjacent to neither of the two others; -1 when none. */
    private static int inlandNeighbourAwayFrom(HexLattice lattice, int cell, int seaCell, int contested) {
        for (int neighbour : lattice.neighbours(cell)) {
            if (lattice.outsideEdgeCount(neighbour) == 0 && !adjacent(lattice, neighbour, seaCell) && !adjacent(lattice, neighbour, contested)) {
                return neighbour;
            }
        }
        return -1;
    }

    private static boolean adjacent(HexLattice lattice, int first, int second) {
        return Arrays.stream(lattice.neighbours(first)).anyMatch(neighbour -> neighbour == second);
    }

    private static Partition seaAndHills(HexLattice lattice) {
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);
        RegionPlan plan = new RegionPlan(List.of(Partitions.biomeIndex(graph, TinyGraphs.SEA), Partitions.biomeIndex(graph, TinyGraphs.HILLS)),
            List.of(SEA_TARGET, HILLS_TARGET));
        return new Partition(graph, lattice, plan);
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
