package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Two touching regions of one biome are one region: the search prices them as their union. Every
 * expected cost is counted by hand on a radius-2 map: land on the centre and its ring of six, sea on
 * the outer ring. Splitting off ring hexes 0-2 gives land parts of 4 and 3 hexes sharing 5 edges
 * (the centre with ring hexes 0, 1 and 2; ring hex 2 with 3; ring hex 5 with 0). Each contact edge
 * costs 4, each hex of size gap 2; the loose shape and the 1-hex minimum add no shape cost.
 */
class SameBiomeContactTest {

    private static final int RADIUS = 2;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final int ONE_HEX_BLOCKS = 100;
    private static final int FIVE_HEXES_BLOCKS = 224;
    private static final int SEVEN_HEXES_BLOCKS = 265;
    private static final int NINE_HEXES_BLOCKS = 300;
    private static final int SEA_MAX_BLOCKS = 400;
    private static final int[][] RING = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
    private static final int MOVED_RING_HEXES = 3;
    private static final int RING_HEX_FOUR = 4;
    /** A rim hex touching ring hex 3 only, so a move there changes one land part, not the other. */
    private static final int[] SEA_BESIDE_RING_HEX_THREE = {-2, 0};

    /** 5 shared edges x 4. */
    private static final long CONTACT = 20;
    /** Union of 7 hexes against a 5-hex limit: 2 hexes x 2. */
    private static final long UNION_TWO_OVER = 4;
    /** Union of 8 hexes against a 5-hex limit: 3 hexes x 2. */
    private static final long UNION_THREE_OVER = 6;
    /** Land of 4 + 3 with ring hex 4 split off: land-land edges 5 and 3 (centre, ring hexes 3 and 5 with ring hex 4) x 4, union 6 of 5 over by 1 x 2. */
    private static final long CHAIN_OF_THREE = 34;
    /** One land hex on the rim, where only sea may lie. */
    private static final long LAND_ON_RIM = 4;
    /** Hills gone from the map after taking the land biome. */
    private static final long MISSING_BIOME = 50;

    @Test
    void touchingRegionsTooLargeTogetherCostTheContactAndTheUnionSizeGap() {
        RegionMap map = splitLand(FIVE_HEXES_BLOCKS);

        assertEquals(CONTACT + UNION_TWO_OVER, map.cost());
        Counters.assertMatchRecount(map, "split");
    }

    @Test
    void touchingRegionsExactlyAtTheLimitTogetherCostOnlyTheContact() {
        RegionMap map = splitLand(SEVEN_HEXES_BLOCKS);

        assertEquals(CONTACT, map.cost());
    }

    @Test
    void touchingRegionsWellWithinTheLimitCostOnlyTheContact() {
        RegionMap map = splitLand(NINE_HEXES_BLOCKS);

        assertEquals(CONTACT, map.cost());
    }

    @Test
    void growingOnePartAwayFromTheSharedEdgeRepricesTheUnion() {
        RegionMap map = splitLand(FIVE_HEXES_BLOCKS);
        int centreRegion = map.regionAt(LATTICE.cellAt(0, 0));

        map.transfer(LATTICE.cellAt(SEA_BESIDE_RING_HEX_THREE[0], SEA_BESIDE_RING_HEX_THREE[1]), centreRegion);

        assertEquals(CONTACT + UNION_THREE_OVER + LAND_ON_RIM, map.cost());
        Counters.assertMatchRecount(map, "after growing one part");
    }

    @Test
    void aChainOfThreeIsPricedPairByPair() {
        RegionMap map = splitLand(FIVE_HEXES_BLOCKS);
        int third = map.addRegion(map.biomeOf(map.regionAt(LATTICE.cellAt(0, 0))));

        map.transfer(ringCell(RING_HEX_FOUR), third);

        assertEquals(CHAIN_OF_THREE, map.cost());
        Counters.assertMatchRecount(map, "chain of three");
    }

    @Test
    void aRegionTakingItsNeighboursBiomeIsPricedAsTheirUnionUntilItChangesBack() {
        RegionMap map = RegionMap.of(HexGraph.of(graphWithHills()), landBesideHills());
        int hillsRegion = map.regionAt(ringCell(0));
        int hills = map.biomeOf(hillsRegion);
        int land = map.biomeOf(map.regionAt(LATTICE.cellAt(0, 0)));

        map.setBiome(hillsRegion, land);
        long asLand = map.cost();
        Counters.assertMatchRecount(map, "hills set to land");
        map.setBiome(hillsRegion, hills);

        assertEquals(CONTACT + UNION_TWO_OVER + MISSING_BIOME, asLand);
        assertEquals(0, map.cost());
        Counters.assertMatchRecount(map, "hills back");
    }

    private static BiomeGraph graph(int landMaxBlocks) {
        return new TinyGraphs().biome(TinyGraphs.SEA, ONE_HEX_BLOCKS, SEA_MAX_BLOCKS).biome(TinyGraphs.LAND, ONE_HEX_BLOCKS, landMaxBlocks)
            .pair(TinyGraphs.SEA, TinyGraphs.LAND).border(TinyGraphs.SEA).graph();
    }

    private static BiomeGraph graphWithHills() {
        return new TinyGraphs().biome(TinyGraphs.SEA, ONE_HEX_BLOCKS, SEA_MAX_BLOCKS).biome(TinyGraphs.LAND, ONE_HEX_BLOCKS, FIVE_HEXES_BLOCKS)
            .biome(TinyGraphs.HILLS, ONE_HEX_BLOCKS, FIVE_HEXES_BLOCKS).pair(TinyGraphs.SEA, TinyGraphs.LAND).pair(TinyGraphs.SEA, TinyGraphs.HILLS)
            .pair(TinyGraphs.LAND, TinyGraphs.HILLS).border(TinyGraphs.SEA).graph();
    }

    /** Land on the centre and the whole ring, then ring hexes 0-2 moved into a second land region. */
    private static RegionMap splitLand(int landMaxBlocks) {
        RegionMap map = RegionMap.of(HexGraph.of(graph(landMaxBlocks)), world(TinyGraphs.LAND));
        int secondLand = map.addRegion(map.biomeOf(map.regionAt(LATTICE.cellAt(0, 0))));
        for (int index = 0; index < MOVED_RING_HEXES; index++) {
            map.transfer(ringCell(index), secondLand);
        }
        return map;
    }

    /** The split map's shape from the start, with hills where the second land region would be. */
    private static WorldLayout landBesideHills() {
        return world(TinyGraphs.HILLS);
    }

    private static WorldLayout world(BiomeId onRingHexesZeroToTwo) {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), TinyGraphs.SEA));
        biomes.set(LATTICE.cellAt(0, 0), TinyGraphs.LAND);
        for (int index = 0; index < RING.length; index++) {
            biomes.set(ringCell(index), index < MOVED_RING_HEXES ? onRingHexesZeroToTwo : TinyGraphs.LAND);
        }
        return new WorldLayout(RADIUS, biomes);
    }

    private static int ringCell(int index) {
        return LATTICE.cellAt(RING[index][0], RING[index][1]);
    }
}
