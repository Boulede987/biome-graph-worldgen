package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.RULE_MIX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.GraphEdits;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class RegionMapTest {

    private static final int RADIUS = 5;
    private static final int WITNESS_RADIUS = 8;
    private static final int WITNESS_BIOMES = 8;
    private static final long WITNESS_SEED = 3;
    private static final long ANY_SEED = 7;
    private static final int MANY_MOVES = 200_000;
    private static final int CHECKED_MOVES = 3_000;
    private static final double HOT = 5.0;
    private static final int EDIT_CHANGES = 3;
    private static final int SINGLE_HEX_RADIUS = 0;
    /** One hex of 100 blocks wide per biome: two such biomes cannot share a one-hex map. */
    private static final int ONE_HEX_BLOCKS = 100;

    @Test
    void anOpenMapHasOneConnectedRegionPerBiome() {
        RegionMap map = RegionMap.open(HexGraph.of(CHAIN), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));

        assertEquals(Collections.nCopies(CHAIN.biomes().size(), 1), map.regionsPerBiome());
        assertEveryRegionConnected(map);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void everyCounterMatchesARecountAfterEachMove(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), random);
        MoveMix moves = new MoveMix(map.hexCount());

        for (int move = 0; move < CHECKED_MOVES; move++) {
            moves.attempt(map, random, HOT);
            Counters.assertMatchRecount(map, "seed " + seed + ", move " + move);
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void everyCounterMatchesARecountOnAnEditedLibraryWorld(long seed) {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, seed);
        BiomeGraph edited = GraphEdits.random(WitnessGraphs.loose(world, seed), world, EDIT_CHANGES, seed);
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = RegionMap.of(HexGraph.of(edited), world);
        MoveMix moves = new MoveMix(map.hexCount());

        for (int move = 0; move < CHECKED_MOVES; move++) {
            moves.attempt(map, random, HOT);
            Counters.assertMatchRecount(map, "seed " + seed + ", move " + move);
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void manyHotMovesKeepTheCostAndEveryRegionConnected(long seed) {
        RegionMap map = afterManyMoves(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), seed);

        Counters.assertMatchRecount(map, "seed " + seed);
        assertEveryRegionConnected(map);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    void manyHotMovesKeepRegionsConnectedOnAMapWithManyBiomes(long seed) {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, seed);

        RegionMap map = afterManyMoves(HexGraph.of(WitnessGraphs.loose(world, seed)), HexLattice.of(WITNESS_RADIUS), seed);

        assertEveryRegionConnected(map);
    }

    @Test
    void aWorldItsGraphWasDerivedFromCostsNothing() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, WITNESS_SEED);

        RegionMap map = RegionMap.of(HexGraph.of(WitnessGraphs.exact(world)), world);

        assertEquals(0, map.cost());
    }

    @Test
    void aMapReadFromAWorldGivesTheWorldBack() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, WITNESS_SEED);

        RegionMap map = RegionMap.of(HexGraph.of(WitnessGraphs.exact(world)), world);

        assertEquals(world, map.toLayout());
    }

    @Test
    void forbiddingAPairTheWorldUsesCostsEachEdgeOfThatContact() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, WITNESS_SEED);
        BiomeGraph exact = WitnessGraphs.exact(world);
        BiomeGraph edited = GraphEdits.apply(exact, world, GraphEdits.Kind.FORBID_USED_PAIR, ANY_SEED);
        long forbiddenEdges = forbiddenEdgeCount(exact, edited, world);

        RegionMap map = RegionMap.of(HexGraph.of(edited), world);

        assertEquals(RuleCost.CONTACT_WEIGHT * forbiddenEdges, map.cost());
    }

    @Test
    void aBiomeAddedToTheGraphIsMissingFromTheOldWorld() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, WITNESS_SEED);
        BiomeGraph edited = GraphEdits.apply(WitnessGraphs.exact(world), world, GraphEdits.Kind.ADD_BIOME, ANY_SEED);
        int added = indexOfAddedBiome(edited, world);

        RegionMap map = RegionMap.of(HexGraph.of(edited), world);

        assertEquals(0, map.regionsPerBiome().get(added));
        assertEquals(new RuleCost(HexGraph.of(edited), biomeIds(edited), map.hexCount()).presenceCost(1), map.cost());
    }

    @Test
    void aWorldWithABiomeTheGraphLacksIsRejected() {
        WorldLayout world = RandomLayouts.grow(WITNESS_RADIUS, WITNESS_BIOMES, WITNESS_SEED);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> RegionMap.of(HexGraph.of(CHAIN), world));

        assertTrue(error.getMessage().contains("not in the graph"), error.getMessage());
    }

    @Test
    void moreBiomesThanHexesIsRejected() {
        BiomeGraph crowded = new TinyGraphs().biome(TinyGraphs.SEA, ONE_HEX_BLOCKS, ONE_HEX_BLOCKS).biome(TinyGraphs.LAND, ONE_HEX_BLOCKS, ONE_HEX_BLOCKS)
            .pair(TinyGraphs.SEA, TinyGraphs.LAND).border(TinyGraphs.SEA).graph();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> RegionMap.open(HexGraph.of(crowded), HexLattice.of(SINGLE_HEX_RADIUS), new SplittableRandom(ANY_SEED)));

        assertTrue(error.getMessage().contains("2 biomes do not fit in 1 hexes"), error.getMessage());
    }

    @Test
    void restoringASnapshotUndoesEveryChange() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        RegionMap.Snapshot before = map.snapshot();
        long costBefore = map.cost();
        WorldLayout layoutBefore = map.toLayout();
        int created = map.addRegion(0);
        map.transfer(firstHexOf(map, 1), created);
        map.setBiome(1, 2);

        map.restore(before);

        assertEquals(costBefore, map.cost());
        assertEquals(layoutBefore, map.toLayout());
        Counters.assertMatchRecount(map, "after restore");
    }

    @Test
    void aSnapshotOfAnotherMapSizeIsRejected() {
        RegionMap small = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        RegionMap large = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS + 1), new SplittableRandom(ANY_SEED));

        assertThrows(IllegalArgumentException.class, () -> small.restore(large.snapshot()));
    }

    @Test
    void aHexMovedIntoAnEmptyRegionMakesItLive() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        int biome = map.biomeOf(0);
        int created = map.addRegion(biome);

        map.transfer(firstHexOf(map, 0), created);

        assertEquals(2, map.liveRegions(biome));
        Counters.assertMatchRecount(map, "after transfer");
    }

    @Test
    void emptyingARegionMakesItsBiomeMissing() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        int region = 0;
        int other = map.neighbouringRegions(region).get(0);

        for (int hex : map.hexesOf(region)) {
            map.transfer(hex, other);
        }

        assertEquals(0, map.liveRegions(map.biomeOf(region)));
        Counters.assertMatchRecount(map, "after emptying");
    }

    @Test
    void aHexCannotMoveIntoItsOwnRegion() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));

        assertThrows(IllegalArgumentException.class, () -> map.transfer(0, map.regionAt(0)));
    }

    @Test
    void aHexCannotMoveIntoARegionThatDoesNotExist() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));

        assertThrows(IllegalArgumentException.class, () -> map.transfer(0, map.slots()));
    }

    @Test
    void changingABiomeRepricesTheMap() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));

        map.setBiome(0, (map.biomeOf(0) + 1) % map.biomeCount());

        Counters.assertMatchRecount(map, "after setBiome");
    }

    @Test
    void changingAnEmptyRegionsBiomeCostsNothing() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        int created = map.addRegion(0);
        long before = map.cost();

        map.setBiome(created, 1);

        assertEquals(before, map.cost());
        Counters.assertMatchRecount(map, "after setBiome on an empty region");
    }

    @Test
    void anUnknownBiomeIsRejected() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));

        assertThrows(IllegalArgumentException.class, () -> map.setBiome(0, map.biomeCount()));
        assertThrows(IllegalArgumentException.class, () -> map.addRegion(map.biomeCount()));
    }

    @Test
    void anAddedRegionReusesAnEmptySlot() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        int first = map.addRegion(0);

        int second = map.addRegion(1);

        assertEquals(first, second);
        assertEquals(1, map.biomeOf(second));
    }

    @Test
    void anAddedRegionGrowsTheSlotsWhenNoneIsEmpty() {
        RegionMap map = RegionMap.open(HexGraph.of(RULE_MIX), HexLattice.of(RADIUS), new SplittableRandom(ANY_SEED));
        int slotsBefore = map.slots();
        long costBefore = map.cost();

        int created = map.addRegion(0);

        assertEquals(slotsBefore, created);
        assertEquals(slotsBefore + 1, map.slots());
        assertEquals(costBefore, map.cost());
    }

    private static RegionMap afterManyMoves(HexGraph graph, HexLattice lattice, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = RegionMap.open(graph, lattice, random);
        MoveMix moves = new MoveMix(map.hexCount());
        for (int move = 0; move < MANY_MOVES; move++) {
            moves.attempt(map, random, HOT);
        }
        return map;
    }

    private static void assertEveryRegionConnected(RegionMap map) {
        for (int region = 0; region < map.slots(); region++) {
            assertTrue(map.size(region) == 0 || Regions.pieces(map, region) == 1, "region " + region + " is cut in pieces");
        }
    }

    private static int firstHexOf(RegionMap map, int region) {
        return map.hexesOf(region).get(0);
    }

    private static long forbiddenEdgeCount(BiomeGraph before, BiomeGraph after, WorldLayout world) {
        HexLattice lattice = HexLattice.of(world.radius());
        long count = 0;
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            for (int neighbour : lattice.neighbours(cell)) {
                count += cell < neighbour && newlyForbidden(before, after, world, cell, neighbour) ? 1 : 0;
            }
        }
        return count;
    }

    private static boolean newlyForbidden(BiomeGraph before, BiomeGraph after, WorldLayout world, int cell, int neighbour) {
        BiomeId here = world.biomeByCell().get(cell);
        BiomeId there = world.biomeByCell().get(neighbour);
        return !here.equals(there) && before.allowedNeighbours(here).contains(there) && !after.allowedNeighbours(here).contains(there);
    }

    private static int indexOfAddedBiome(BiomeGraph edited, WorldLayout world) {
        List<BiomeId> ids = biomeIds(edited);
        for (int biome = 0; biome < ids.size(); biome++) {
            if (!world.biomeByCell().contains(ids.get(biome))) {
                return biome;
            }
        }
        throw new AssertionError("every biome of the edited graph is in the world");
    }

    private static List<BiomeId> biomeIds(BiomeGraph graph) {
        return HexGraph.of(graph).biomes().stream().map(BiomeNode::id).toList();
    }
}
