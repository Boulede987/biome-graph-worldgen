package biomegraph.layout;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;
import biomegraph.tier1.HexGraph;

class UsableLibraryWorldsTest {

    private static final int ONE_HEX_BLOCKS = 100;
    private static final HexGraph SEA_ONLY = HexGraph.of(new TinyGraphs().biome(SEA, ONE_HEX_BLOCKS, ONE_HEX_BLOCKS).border(SEA).graph());
    private static final WorldLayout SEA_WORLD = oneHex(SEA);
    private static final WorldLayout LAND_WORLD = oneHex(LAND);

    @Test
    void worldsFollowingTheGraphAreKeptInNameOrder() {
        TreeMap<String, WorldLayout> worlds = new TreeMap<>();
        worlds.put("b.txt", SEA_WORLD);
        worlds.put("a.txt", SEA_WORLD);

        UsableLibraryWorlds result = UsableLibraryWorlds.of(SEA_ONLY, worlds);

        assertEquals(List.of(SEA_WORLD, SEA_WORLD), result.usable());
        assertEquals(List.of("a.txt", "b.txt"), result.usableNames());
        assertEquals(List.of(), result.rejected());
    }

    @Test
    void aWorldBreakingTheGraphIsRejectedByNameWithItsFirstBrokenRule() {
        TreeMap<String, WorldLayout> worlds = new TreeMap<>();
        worlds.put("good.txt", SEA_WORLD);
        worlds.put("old.txt", LAND_WORLD);

        UsableLibraryWorlds result = UsableLibraryWorlds.of(SEA_ONLY, worlds);

        assertEquals(List.of(SEA_WORLD), result.usable());
        assertEquals(List.of("good.txt"), result.usableNames());
        assertEquals(1, result.rejected().size());
        assertTrue(result.rejected().get(0).startsWith("old.txt (1 broken rules, first: DELETED_BIOME " + LAND), result.rejected().get(0));
    }

    private static WorldLayout oneHex(BiomeId biome) {
        return new WorldLayout(0, List.of(biome));
    }
}
