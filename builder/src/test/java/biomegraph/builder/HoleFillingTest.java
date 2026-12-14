package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class HoleFillingTest {

    private static final int NO_BUFFER_RADIUS = 6;
    private static final int SEA_TARGET = 60;
    private static final int HILLS_TARGET = 9;
    private static final int SEA_REGION = 0;
    private static final int HILLS_REGION = 1;
    private static final int RING_RADIUS = 1;
    private static final int RING_HALF = 3;
    /** Graph order sorts by id: land, sea, shore. */
    private static final int LAND_REGION = 0;
    private static final int RING_SEA_REGION = 1;
    private static final int SHORE_REGION = 2;
    private static final int INNER_HOLE_RADIUS = 2;
    /** SHORE, the only buffer between SEA and LAND, needs 4 hexes: more than the one-hex hole, within the 5 hexes the map has spare. */
    private static final BiomeGraph MID_SHORE = coast(200);
    /** SHORE needs 25 hexes: more than the whole 7-hex map. */
    private static final BiomeGraph LARGE_SHORE = coast(500);

    /** Growth leaves the strip between SEA and HILLS open; new regions of buffer biomes take it without an illegal contact. */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void holesBetweenBiomesThatMayNotTouchGetLegalRegions(long seed) {
        Partition partition = grownSeaAndHills(seed);
        int unclaimedBefore = partition.unclaimedCount();

        int added = HoleFilling.fill(partition, new SplittableRandom(seed));

        assertTrue(added > 0, "no region added");
        assertTrue(partition.unclaimedCount() < unclaimedBefore);
        assertEquals(0, partition.illegalContacts());
        assertEquals(0, partition.deadCells());
        for (int region = 0; region < partition.regionCount(); region++) {
            assertEquals(1, Regions.count(partition, region), "region " + region + " is empty or split");
        }
    }

    @Test
    void aHoleSmallerThanEveryLegalMinimumStillGetsARegion() {
        HexLattice lattice = HexLattice.of(RING_RADIUS);
        Partition partition = ring(MID_SHORE, lattice, RING_SEA_REGION, LAND_REGION);
        int centre = lattice.cellAt(0, 0);
        int illegalInTheRing = partition.illegalContacts();

        int added = HoleFilling.fill(partition, new SplittableRandom(1));

        assertEquals(1, added);
        assertEquals(partition.indexOf(SHORE), partition.biomeAt(centre));
        assertEquals(illegalInTheRing, partition.illegalContacts());
    }

    /** Regions' minima must fit the map: a region the map cannot hold at its minimum is never added. */
    @Test
    void aRegionWhoseMinimumExceedsTheSpareCellsIsNotAdded() {
        HexLattice lattice = HexLattice.of(RING_RADIUS);
        Partition partition = ring(LARGE_SHORE, lattice, RING_SEA_REGION, LAND_REGION);

        assertEquals(0, HoleFilling.fill(partition, new SplittableRandom(1)));
    }

    /** Inside a SEA rim, LAND (1 hex) and SHORE (4 hexes) both fit the 7-hex hole; a SEA copy (9 hexes) does not. */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void theBiomeWithTheSmallerMinimumIsPreferred(long seed) {
        HexLattice lattice = HexLattice.of(INNER_HOLE_RADIUS);
        BiomeGraph allTouch = new TinyGraphs().biome(SEA, 300, 1000).biome(SHORE, 200, 1000).biome(LAND, 100, 1000)
            .pair(SEA, SHORE).pair(SHORE, LAND).pair(SEA, LAND).border(SEA, SHORE, LAND).graph();
        Partition partition = new Partition(HexGraph.of(allTouch), lattice, new RegionPlan(List.of(LAND_REGION, RING_SEA_REGION), List.of(1, 1)));
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (lattice.outsideEdgeCount(cell) > 0) {
                partition.assign(cell, RING_SEA_REGION);
            }
        }

        HoleFilling.fill(partition, new SplittableRandom(seed));

        assertEquals(partition.indexOf(LAND), partition.biomeAt(lattice.cellAt(0, 0)));
    }

    /**
     * The centre touches a LAND and a SHORE cell: only those two may fill it, and a second copy may not
     * touch the first, so only a shallower hex can start a region.
     */
    @Test
    void aHoleWhoseDeepestHexHasNoUsableBiomeIsSeededElsewhere() {
        HexLattice lattice = HexLattice.of(INNER_HOLE_RADIUS);
        BiomeGraph chain = new TinyGraphs().biome(SEA, 100, 1000).biome(SHORE, 100, 1000).biome(LAND, 100, 1000)
            .pair(SEA, SHORE).pair(SHORE, LAND).border(SEA).graph();
        Partition partition = new Partition(HexGraph.of(chain), lattice,
            new RegionPlan(List.of(LAND_REGION, RING_SEA_REGION, SHORE_REGION), List.of(1, 1, 1)));
        int[] ring = lattice.neighbours(lattice.cellAt(0, 0));
        partition.assign(ring[0], LAND_REGION);
        partition.assign(ring[RING_HALF], SHORE_REGION);

        int added = HoleFilling.fill(partition, new SplittableRandom(1));

        assertTrue(added > 0, "no region added");
        assertEquals(0, partition.illegalContacts());
    }

    /** Inside a SEA rim, LAND and SHORE regions hold at most 4 hexes each, so the interior takes many passes to fill. */
    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void fillingStopsOnlyWhenNoHoleCanTakeARegion(long seed) {
        HexLattice lattice = HexLattice.of(NO_BUFFER_RADIUS);
        BiomeGraph smallInland = new TinyGraphs().biome(SEA, 100, 10_000).biome(SHORE, 100, 200).biome(LAND, 100, 200)
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA).graph();
        Partition partition = new Partition(HexGraph.of(smallInland), lattice, new RegionPlan(List.of(LAND_REGION, RING_SEA_REGION), List.of(1, 1)));
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (lattice.outsideEdgeCount(cell) > 0) {
                partition.assign(cell, RING_SEA_REGION);
            }
        }
        SplittableRandom random = new SplittableRandom(seed);
        HoleFilling.fill(partition, random);

        assertEquals(0, HoleFilling.fill(partition, random));
    }

    @Test
    void aFullMapGetsNoRegion() {
        HexLattice lattice = HexLattice.of(RING_RADIUS);
        Partition partition = ring(MID_SHORE, lattice, RING_SEA_REGION, RING_SEA_REGION);
        partition.assign(lattice.cellAt(0, 0), RING_SEA_REGION);

        assertEquals(0, HoleFilling.fill(partition, new SplittableRandom(1)));
    }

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

    private static BiomeGraph coast(int shoreMinBlocks) {
        return new TinyGraphs().biome(SEA, 100, 1000).biome(SHORE, shoreMinBlocks, 1000).biome(LAND, 100, 1000)
            .pair(SEA, SHORE).pair(SHORE, LAND).border(SEA, SHORE, LAND).graph();
    }

    /**
     * Planned LAND and SEA regions only (region index = biome index), so SHORE's minimum is not yet
     * spent; three rim hexes hold one region, the other three the second.
     */
    private static Partition ring(BiomeGraph graph, HexLattice lattice, int firstRegion, int secondRegion) {
        RegionPlan plan = new RegionPlan(List.of(LAND_REGION, RING_SEA_REGION), List.of(1, 1));
        Partition partition = new Partition(HexGraph.of(graph), lattice, plan);
        int[] ring = lattice.neighbours(lattice.cellAt(0, 0));
        for (int side = 0; side < ring.length; side++) {
            partition.assign(ring[side], side < RING_HALF ? firstRegion : secondRegion);
        }
        return partition;
    }
}
