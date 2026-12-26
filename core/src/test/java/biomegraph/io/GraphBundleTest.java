package biomegraph.io;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.TinyGraphs;
import biomegraph.layout.WorldLayout;

class GraphBundleTest {

    private static final int ONE_HEX_BLOCKS = 100;
    private static final BiomeGraph GRAPH = new TinyGraphs().biome(SEA, ONE_HEX_BLOCKS, ONE_HEX_BLOCKS).biome(LAND, ONE_HEX_BLOCKS, ONE_HEX_BLOCKS)
        .pair(SEA, LAND).border(SEA).graph();
    private static final String GRAPH_TEXT = GraphWriter.write(GRAPH);
    private static final String SEA_TEXT = "radius 0\n" + SEA + "\n";
    private static final String LAND_TEXT = "radius 0\n" + LAND + "\n";

    @Test
    void libraryWorldsAreOrderedByNameWhateverOrderTheyArriveIn() {
        Map<String, String> arrival = new LinkedHashMap<>();
        arrival.put("pack:worlds/b.txt", LAND_TEXT);
        arrival.put("pack:worlds/a.txt", SEA_TEXT);

        GraphBundle bundle = GraphBundle.fromTexts(GRAPH_TEXT, arrival);

        assertEquals(List.of(new WorldLayout(0, List.of(SEA)), new WorldLayout(0, List.of(LAND))), bundle.libraryWorldList());
        assertEquals(GRAPH, bundle.graph());
    }

    @Test
    void theFingerprintCoversTheWorldsInNameOrder() {
        Map<String, String> arrival = new LinkedHashMap<>();
        arrival.put("pack:worlds/b.txt", LAND_TEXT);
        arrival.put("pack:worlds/a.txt", SEA_TEXT);

        GraphBundle bundle = GraphBundle.fromTexts(GRAPH_TEXT, arrival);

        assertEquals(GraphFingerprint.of(GRAPH_TEXT, List.of(SEA_TEXT, LAND_TEXT)), bundle.fingerprint());
    }

    @Test
    void aBadLibraryWorldIsNamedInTheError() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> GraphBundle.fromTexts(GRAPH_TEXT, Map.of("pack:worlds/bad.txt", "radius 0\n")));

        assertTrue(error.getMessage().startsWith("pack:worlds/bad.txt"), error.getMessage());
    }
}
