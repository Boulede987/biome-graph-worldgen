package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class RegionRelocationTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final int RELOCATIONS = 20_000;
    private static final int CHECK_EVERY = 50;
    private static final double ACCEPT_ALL = 1e9;
    /** Any rise in cost is refused at this temperature. */
    private static final double REFUSE_RISES = 1e-9;
    private static final int SINGLE_PIECE = 1;
    private static final int REFUSAL_ATTEMPTS = 2_000;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4})
    void keptRelocationsLeaveEveryRegionWholeAndTheCountersRight(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = openMap(seed, random);
        RegionRelocation relocation = new RegionRelocation();
        int slots = map.slots();

        int kept = relocateAndCheck(map, relocation, random, ACCEPT_ALL, seed);

        assertTrue(kept > 0, "no relocation was kept");
        assertEquals(slots, map.slots(), "the number of regions changed");
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4})
    void everyRefusedRelocationLeavesTheMapAsItWas(long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = openMap(seed, random);
        RegionRelocation relocation = new RegionRelocation();

        for (int attempt = 0; attempt < REFUSAL_ATTEMPTS; attempt++) {
            attemptAndCheckRefusal(map, relocation, random, "seed " + seed + ", relocation " + attempt);
        }
    }

    private static RegionMap openMap(long seed, SplittableRandom random) {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, seed);
        return RegionMap.open(HexGraph.of(WitnessGraphs.loose(world, seed)), HexLattice.of(RADIUS), random);
    }

    private static int relocateAndCheck(RegionMap map, RegionRelocation relocation, SplittableRandom random, double temperature, long seed) {
        int kept = 0;
        for (int attempt = 0; attempt < RELOCATIONS; attempt++) {
            kept += relocation.attempt(map, random, temperature) ? 1 : 0;
            if (attempt % CHECK_EVERY == 0) {
                assertWholeRegions(map, "seed " + seed + ", relocation " + attempt);
                Counters.assertMatchRecount(map, "seed " + seed + ", relocation " + attempt);
            }
        }
        assertWholeRegions(map, "seed " + seed + ", end");
        return kept;
    }

    private static void attemptAndCheckRefusal(RegionMap map, RegionRelocation relocation, SplittableRandom random, String context) {
        RegionMap.Snapshot before = map.snapshot();
        long costBefore = map.cost();
        if (relocation.attempt(map, random, REFUSE_RISES)) {
            return;
        }
        assertEquals(costBefore, map.cost(), context);
        assertArrayEquals(before.regionAt(), map.snapshot().regionAt(), context + ": hexes moved");
        Counters.assertMatchRecount(map, context);
    }

    private static void assertWholeRegions(RegionMap map, String context) {
        for (int region = 0; region < map.slots(); region++) {
            assertTrue(map.size(region) > 0, context + ": region " + region + " is empty");
            assertEquals(SINGLE_PIECE, Regions.pieces(map, region), context + ": region " + region + " is cut in pieces");
        }
    }
}
