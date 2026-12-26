package biomegraph.layout;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.graph.TinyGraphs;

class ReliefPickTest {

    private static final int ONE_HEX_BLOCKS = 100;
    private static final int MANY_HEXES_BLOCKS = 1000;
    private static final ReliefId PLAINS = ReliefId.parse("test:relief/plains");
    private static final ReliefId FLAT = ReliefId.parse("test:relief/flat");
    private static final ReliefId FLAT_OCEAN = ReliefId.parse("test:relief/flat_ocean");
    private static final BiomeGraph PLAIN = new TinyGraphs().biome(SEA, ONE_HEX_BLOCKS, MANY_HEXES_BLOCKS).biome(LAND, ONE_HEX_BLOCKS, MANY_HEXES_BLOCKS)
        .pair(SEA, LAND).border(SEA).graph();
    private static final BiomeGraph GRAPH = withReliefs(Map.of(LAND, List.of(PLAINS, FLAT), SEA, List.of(FLAT_OCEAN)));
    /** Radius 1: land in the centre and the three hexes after it, sea in the other three. */
    private static final WorldLayout LAYOUT = new WorldLayout(1, List.of(LAND, LAND, LAND, LAND, SEA, SEA, SEA));
    private static final int SEEDS = 64;

    @Test
    void everyHexOfARegionTakesTheSameRelief() {
        for (long seed = 0; seed < SEEDS; seed++) {
            List<ReliefId> reliefs = ReliefPick.of(GRAPH, LAYOUT, seed);

            assertEquals(1, Set.copyOf(reliefs.subList(0, 4)).size(), "seed " + seed + ": " + reliefs);
            assertEquals(List.of(FLAT_OCEAN, FLAT_OCEAN, FLAT_OCEAN), reliefs.subList(4, 7), "seed " + seed);
        }
    }

    @Test
    void theSameSeedGivesTheSameReliefs() {
        assertEquals(ReliefPick.of(GRAPH, LAYOUT, 9), ReliefPick.of(GRAPH, LAYOUT, 9));
    }

    @Test
    void seedsReachEachOfABiomesReliefs() {
        Set<ReliefId> reached = new HashSet<>();
        LongStream.range(0, SEEDS).forEach(seed -> reached.add(ReliefPick.of(GRAPH, LAYOUT, seed).get(0)));

        assertEquals(Set.of(PLAINS, FLAT), reached);
    }

    @Test
    void aBiomeWithoutReliefIsNamed() {
        BiomeGraph seaOnly = withReliefs(Map.of(SEA, List.of(FLAT_OCEAN)));

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> ReliefPick.of(seaOnly, LAYOUT, 1));

        assertTrue(error.getMessage().startsWith(LAND + " has no relief"), error.getMessage());
    }

    private static BiomeGraph withReliefs(Map<BiomeId, List<ReliefId>> reliefs) {
        return new BiomeGraph(PLAIN.biomes(), PLAIN.allowedPairs(), PLAIN.borderNeighbours(), PLAIN.spawnBiomes(), reliefs);
    }
}
