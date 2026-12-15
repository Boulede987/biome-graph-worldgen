package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Test helper: every counter a map keeps equals the same counter recounted from scratch. */
final class Counters {

    private Counters() {
    }

    static void assertMatchRecount(RegionMap map, String context) {
        RegionMap recount = map.recounted();
        assertEquals(recount.slots(), map.slots(), context + ": slots");
        for (int region = 0; region < map.slots(); region++) {
            assertRegionMatches(map, recount, region, context + ", region " + region);
        }
        assertEquals(recount.regionsPerBiome(), map.regionsPerBiome(), context + ": live regions per biome");
        assertEquals(recount.cost(), map.cost(), context + ": cost");
    }

    private static void assertRegionMatches(RegionMap map, RegionMap recount, int region, String context) {
        assertEquals(recount.size(region), map.size(region), context + ": size");
        assertEquals(recount.internalEdges(region), map.internalEdges(region), context + ": internal edges");
        assertEquals(recount.rimHexes(region), map.rimHexes(region), context + ": rim hexes");
        assertEquals(recount.thinHexes(region), map.thinHexes(region), context + ": thin hexes");
        for (int other = 0; other < map.slots(); other++) {
            assertEquals(recount.sharedEdges(region, other), map.sharedEdges(region, other), context + ": edges with " + other);
        }
        for (int biome = 0; biome < map.biomeCount(); biome++) {
            assertEquals(recount.biomeContacts(region, biome), map.biomeContacts(region, biome), context + ": contacts with biome " + biome);
        }
    }
}
