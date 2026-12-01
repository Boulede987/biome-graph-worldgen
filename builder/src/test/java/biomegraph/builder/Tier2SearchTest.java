package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.TinyGraphs;
import biomegraph.layout.LayoutHash;
import biomegraph.tier1.HexGraph;

class Tier2SearchTest {

    private static final int RADIUS = 5;
    private static final double GENEROUS_WALL_SECONDS = 120;
    private static final double SHORT_WALL_SECONDS = 1;
    private static final int MOST_THREADS = 6;

    /** At most 5 hexes of biome for a 91-hex map: no world exists. */
    private static final BiomeGraph NO_WORLD = new TinyGraphs()
        .biome(SEA, 100, 200).biome(LAND, 100, 100).pair(SEA, LAND).border(SEA).graph();

    @Test
    void theWitnessSeedDoesNotDependOnTheThreadCount() {
        HexGraph graph = HexGraph.of(BuilderFixtures.CHAIN);

        Witness alone = assertInstanceOf(Witness.class, search(graph, 1, GENEROUS_WALL_SECONDS));
        Witness parallel = assertInstanceOf(Witness.class, search(graph, MOST_THREADS, GENEROUS_WALL_SECONDS));

        assertEquals(alone.seed(), parallel.seed());
        assertEquals(LayoutHash.of(alone.layout()), LayoutHash.of(parallel.layout()));
    }

    @Test
    void aGraphWithNoWorldRunsOutOfTime() {
        assertInstanceOf(NoWitness.class, search(HexGraph.of(NO_WORLD), MOST_THREADS, SHORT_WALL_SECONDS));
    }

    private static Tier2Outcome search(HexGraph graph, int threads, double wallSeconds) {
        return new Tier2Search().search(graph, RADIUS, new SearchSettings(threads, wallSeconds, BuilderFixtures.ONE_REGION_PER_BIOME));
    }
}
