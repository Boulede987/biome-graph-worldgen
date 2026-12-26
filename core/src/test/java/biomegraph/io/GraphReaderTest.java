package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.GraphRuleException;
import biomegraph.graph.Requirement;
import biomegraph.graph.WidthRange;

class GraphReaderTest {

    private static final BiomeId OCEAN = BiomeId.parse("minecraft:ocean");
    private static final BiomeId LUKEWARM_OCEAN = BiomeId.parse("minecraft:lukewarm_ocean");
    private static final BiomeId BEACH = BiomeId.parse("minecraft:beach");

    private static final String BEACH_START = "{\"id\": \"minecraft:beach\", ";
    private static final String OCEAN_START = "{\"id\": \"minecraft:ocean\", ";
    private static final String VALID = """
        {
          "schemaVersion": 1,
          "biomes": [
            {"id": "minecraft:ocean", "widthBlocks": {"min": 650, "max": 1000}, "shape": {"profile": "compact", "maxPerimeterRatio": 1.5}},
            {"id": "minecraft:lukewarm_ocean", "widthBlocks": {"min": 650, "max": 1000}, "shape": {"profile": "compact", "maxPerimeterRatio": 1.5}},
            {"id": "minecraft:beach", "widthBlocks": {"min": 300, "max": 700}, "maxWidthBlocks": 200,
             "shape": {"profile": "elongated", "minPerimeterRatio": 1.5},
             "requirements": [["minecraft:ocean", "minecraft:lukewarm_ocean"]]}
          ],
          "allowedPairs": [
            {"biomes": ["minecraft:beach", "minecraft:ocean"], "blendWidthBlocks": 10},
            {"biomes": ["minecraft:beach", "minecraft:lukewarm_ocean"]},
            {"biomes": ["minecraft:lukewarm_ocean", "minecraft:ocean"]}
          ],
          "border": {"allowedNeighbours": ["minecraft:ocean", "minecraft:lukewarm_ocean"]}
        }
        """;

    @Test
    void readsEveryFieldOfAValidGraph() {
        BiomeGraph graph = GraphReader.read(VALID);

        BiomeNode beach = graph.node(BEACH);
        assertAll(
            () -> assertEquals(List.of(BEACH, LUKEWARM_OCEAN, OCEAN), graph.biomes().stream().map(BiomeNode::id).toList()),
            () -> assertEquals(new WidthRange(300, 700), beach.width()),
            () -> assertEquals(OptionalInt.of(200), beach.maxWidthBlocks()),
            () -> assertEquals(new ElongatedShape(1.5), beach.shape()),
            () -> assertEquals(List.of(new Requirement(List.of(OCEAN, LUKEWARM_OCEAN))), beach.requirements()),
            () -> assertEquals(new CompactShape(1.5), graph.node(OCEAN).shape()),
            () -> assertEquals(OptionalInt.empty(), graph.node(OCEAN).maxWidthBlocks()),
            () -> assertEquals(Set.of(BEACH, LUKEWARM_OCEAN, BiomeGraph.BORDER), graph.allowedNeighbours(OCEAN)),
            () -> assertEquals(Set.of(OCEAN, LUKEWARM_OCEAN), graph.allowedNeighbours(BiomeGraph.BORDER)),
            () -> assertEquals(OptionalInt.of(10), graph.allowedPairs().stream().filter(pair -> pair.second().equals(OCEAN) && pair.first().equals(BEACH)).findFirst().orElseThrow().blendWidthBlocks())
        );
    }

    @Test
    void biomesMarkedSpawnAreTheSpawnBiomes() {
        String json = withField(withField(VALID, BEACH_START, "\"spawn\": true, "), OCEAN_START, "\"spawn\": false, ");

        BiomeGraph graph = GraphReader.read(json);

        assertEquals(new TreeSet<>(List.of(BEACH)), graph.spawnBiomes());
    }

    @Test
    void aGraphWithoutSpawnFlagsHasNoSpawnBiome() {
        assertEquals(new TreeSet<>(), GraphReader.read(VALID).spawnBiomes());
    }

    @Test
    void rejectsASpawnFlagThatIsNotABoolean() {
        assertRejected(withField(VALID, BEACH_START, "\"spawn\": \"yes\", "), "minecraft:beach", "spawn");
    }

    @Test
    void reliefsAreReadInTheirListedOrder() {
        String json = withField(VALID, BEACH_START, "\"reliefs\": [\"test:relief/plains\", \"test:relief/flat\"], ");

        BiomeGraph graph = GraphReader.read(json);

        assertEquals(List.of(ReliefId.parse("test:relief/plains"), ReliefId.parse("test:relief/flat")), graph.reliefsOf(BEACH));
        assertEquals(List.of(), graph.reliefsOf(OCEAN));
    }

    @Test
    void rejectsAReliefThatIsNotAnId() {
        assertRejected(withField(VALID, BEACH_START, "\"reliefs\": [\"flat\"], "), "minecraft:beach", "reliefs");
        assertRejected(withField(VALID, BEACH_START, "\"reliefs\": [3], "), "minecraft:beach", "reliefs");
    }

    @Test
    void rejectsAReliefListedTwice() {
        String json = withField(VALID, BEACH_START, "\"reliefs\": [\"test:relief/flat\", \"test:relief/flat\"], ");

        GraphRuleException error = assertThrows(GraphRuleException.class, () -> GraphReader.read(json));

        assertEquals("minecraft:beach, field reliefs: lists a relief twice: [test:relief/flat, test:relief/flat]", error.getMessage());
    }

    @Test
    void rejectsAMissingField() {
        assertRejected(VALID.replace("\"widthBlocks\": {\"min\": 300, \"max\": 700}, ", ""), "minecraft:beach", "widthBlocks");
    }

    @Test
    void rejectsAnUnknownField() {
        assertRejected(VALID.replace("\"maxWidthBlocks\": 200", "\"maxWidth\": 200"), "minecraft:beach", "maxWidth");
    }

    @Test
    void rejectsAPairNamingAnUnknownBiome() {
        assertRejected(VALID.replace("[\"minecraft:lukewarm_ocean\", \"minecraft:ocean\"]", "[\"minecraft:lukewarm_ocean\", \"minecraft:desert\"]"),
            "minecraft:desert", "allowedPairs");
    }

    @Test
    void rejectsADuplicatePairInEitherOrder() {
        assertRejected(VALID.replace("{\"biomes\": [\"minecraft:lukewarm_ocean\", \"minecraft:ocean\"]}",
            "{\"biomes\": [\"minecraft:lukewarm_ocean\", \"minecraft:ocean\"]}, {\"biomes\": [\"minecraft:ocean\", \"minecraft:lukewarm_ocean\"]}"),
            "minecraft:lukewarm_ocean", "allowedPairs");
    }

    @Test
    void rejectsASelfPair() {
        assertRejected(VALID.replace("[\"minecraft:lukewarm_ocean\", \"minecraft:ocean\"]", "[\"minecraft:ocean\", \"minecraft:ocean\"]"),
            "minecraft:ocean", "allowedPairs");
    }

    @Test
    void rejectsAMinimumAboveTheMaximum() {
        assertRejected(VALID.replace("{\"min\": 300, \"max\": 700}", "{\"min\": 800, \"max\": 700}"), "minecraft:beach", "widthBlocks");
    }

    @Test
    void rejectsAnUnknownShapeProfile() {
        assertRejected(VALID.replace("\"profile\": \"elongated\"", "\"profile\": \"spiral\""), "minecraft:beach", "shape");
    }

    @Test
    void rejectsAPerimeterRatioBelowOne() {
        assertRejected(VALID.replace("\"minPerimeterRatio\": 1.5", "\"minPerimeterRatio\": 0.5"), "minecraft:beach", "shape");
    }

    @Test
    void rejectsARequirementNamingAnUnknownBiome() {
        assertRejected(VALID.replace("[[\"minecraft:ocean\", \"minecraft:lukewarm_ocean\"]]", "[[\"minecraft:warm_ocean\"]]"),
            "minecraft:beach", "requirements");
    }

    @Test
    void rejectsABorderNeighbourThatIsUnknown() {
        assertRejected(VALID.replace("\"allowedNeighbours\": [\"minecraft:ocean\", ", "\"allowedNeighbours\": [\"minecraft:warm_ocean\", "),
            "minecraft:warm_ocean", "border");
    }

    @Test
    void rejectsABiomeUsingTheBorderId() {
        assertRejected(VALID.replace("\"id\": \"minecraft:ocean\"", "\"id\": \"biomegraph:border_deep_ocean\""),
            "biomegraph:border_deep_ocean", "id");
    }

    @Test
    void rejectsADuplicateBiome() {
        assertRejected(VALID.replace("\"id\": \"minecraft:lukewarm_ocean\"", "\"id\": \"minecraft:ocean\""), "minecraft:ocean", "id");
    }

    @Test
    void rejectsAFractionalWidth() {
        assertRejected(VALID.replace("\"max\": 700", "\"max\": 700.5"), "minecraft:beach", "widthBlocks");
    }

    @Test
    void rejectsAnUnsupportedSchemaVersion() {
        assertRejected(VALID.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"), "graph", "schemaVersion");
    }

    /** Fails when the anchor is missing, so a changed fixture cannot turn a test into a no-op. */
    private static String withField(String json, String biomeStart, String field) {
        assertTrue(json.contains(biomeStart), "fixture lacks " + biomeStart);
        return json.replace(biomeStart, biomeStart + field);
    }

    private static void assertRejected(String json, String expectedSubject, String expectedField) {
        GraphRuleException error = assertThrows(GraphRuleException.class, () -> GraphReader.read(json));
        assertAll(
            () -> assertTrue(error.getMessage().contains(expectedSubject), () -> "message lacks " + expectedSubject + ": " + error.getMessage()),
            () -> assertTrue(error.getMessage().contains(expectedField), () -> "message lacks " + expectedField + ": " + error.getMessage())
        );
    }
}
