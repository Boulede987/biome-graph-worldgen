package biomegraph.tier1;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;

class RadiusSearchTest {

    private static final BiomeId RIM = BiomeId.parse("test:rim");
    private static final BiomeId INLAND = BiomeId.parse("test:inland");
    private static final int SEARCH_CAP = 40;

    /** rim 1..24 hexes is the only border biome; inland 25..64 hexes. Fits from R = 4, ring outgrows rim from R = 5. */
    private static HexGraph ringLimitedGraph() {
        return new TestGraphs()
            .biome(RIM, 100, 490, new CompactShape(1.5))
            .biome(INLAND, 500, 800, new CompactShape(1.5))
            .pair(RIM, INLAND)
            .border(RIM)
            .hexGraph();
    }

    @Test
    void lowerBoundIsTheSmallestRadiusPassingEveryRadiusCheck() {
        assertEquals(OptionalInt.of(4), RadiusSearch.standard(SEARCH_CAP).lowerBound(ringLimitedGraph()));
    }

    @Test
    void fillRadiusSkipsRadiiWhereARadiusCheckFails() {
        RadiusSearch search = RadiusSearch.standard(SEARCH_CAP);
        HexGraph graph = ringLimitedGraph();

        assertAll(
            () -> assertEquals(OptionalInt.empty(), search.fillRadius(graph, 4, 0.3)),
            () -> assertEquals(OptionalInt.of(4), search.fillRadius(graph, 4, 0.5))
        );
    }

    @Test
    void fillRadiusIsTheSmallestPassingRadiusUnderTheFillTarget() {
        HexGraph graph = TestGraphs.valid().hexGraph();

        assertEquals(OptionalInt.of(7), RadiusSearch.standard(SEARCH_CAP).fillRadius(graph, 6, 0.6));
    }

    @Test
    void lowerBoundIsEmptyWhenNoRadiusUpToTheCapPasses() {
        assertEquals(OptionalInt.empty(), RadiusSearch.standard(3).lowerBound(ringLimitedGraph()));
    }
}
