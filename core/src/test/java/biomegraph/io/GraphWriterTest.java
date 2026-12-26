package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.WidthRange;

class GraphWriterTest {

    private static final BiomeId OCEAN = BiomeId.parse("minecraft:ocean");
    private static final BiomeId WARM_OCEAN = BiomeId.parse("minecraft:warm_ocean");
    private static final BiomeId BEACH = BiomeId.parse("minecraft:beach");

    @Test
    void writtenGraphReadsBackEqual() {
        BiomeGraph graph = new BiomeGraph(
            List.of(
                new BiomeNode(OCEAN, new WidthRange(650, 1000), OptionalInt.empty(), new CompactShape(1.5), List.of()),
                new BiomeNode(WARM_OCEAN, new WidthRange(650, 1000), OptionalInt.empty(), new CompactShape(1.25), List.of()),
                new BiomeNode(BEACH, new WidthRange(300, 700), OptionalInt.of(200), new ElongatedShape(1.5),
                    List.of(new Requirement(List.of(OCEAN, WARM_OCEAN)), new Requirement(List.of(BiomeGraph.BORDER))))
            ),
            List.of(
                new AllowedPair(OCEAN, BEACH, OptionalInt.of(10)),
                new AllowedPair(WARM_OCEAN, BEACH, OptionalInt.empty()),
                new AllowedPair(OCEAN, WARM_OCEAN, OptionalInt.of(16))
            ),
            new TreeSet<>(List.of(OCEAN, WARM_OCEAN)),
            new TreeSet<>(List.of(BEACH)),
            Map.of(BEACH, List.of(ReliefId.parse("test:relief/plains"), ReliefId.parse("test:relief/flat")), OCEAN, List.of(ReliefId.parse("test:relief/flat_ocean")))
        );

        String written = GraphWriter.write(graph);

        assertEquals(graph, GraphReader.read(written));
    }

    @Test
    void writingTheSameGraphTwiceGivesTheSameText() {
        BiomeGraph graph = new BiomeGraph(
            List.of(
                new BiomeNode(WARM_OCEAN, new WidthRange(650, 1000), OptionalInt.empty(), new CompactShape(1.5), List.of()),
                new BiomeNode(OCEAN, new WidthRange(650, 1000), OptionalInt.empty(), new CompactShape(1.5), List.of())
            ),
            List.of(new AllowedPair(WARM_OCEAN, OCEAN, OptionalInt.empty())),
            new TreeSet<>(List.of(WARM_OCEAN, OCEAN))
        );

        assertEquals(GraphWriter.write(graph), GraphWriter.write(GraphReader.read(GraphWriter.write(graph))));
    }
}
