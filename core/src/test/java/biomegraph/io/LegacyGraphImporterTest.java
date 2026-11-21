package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.GraphRuleException;
import biomegraph.graph.Requirement;
import biomegraph.graph.WidthRange;

class LegacyGraphImporterTest {

    private static final BiomeId OCEAN = BiomeId.parse("minecraft:ocean");
    private static final BiomeId DEEP_OCEAN = BiomeId.parse("minecraft:deep_ocean");
    private static final BiomeId LUKEWARM_OCEAN = BiomeId.parse("minecraft:lukewarm_ocean");
    private static final BiomeId BEACH = BiomeId.parse("minecraft:beach");
    private static final BiomeId PLAINS = BiomeId.parse("minecraft:plains");

    private static final String LEGACY = """
        {"nodes":[
          {"namespace":"minecraft","path":"ocean","minWidthBlocks":650,"maxWidthBlocks":1000,"selfAdjacencyLimit":2147483647,"requirement":""},
          {"namespace":"minecraft","path":"deep_ocean","minWidthBlocks":650,"maxWidthBlocks":1500,"selfAdjacencyLimit":2147483647,"requirement":""},
          {"namespace":"minecraft","path":"lukewarm_ocean","minWidthBlocks":650,"maxWidthBlocks":1000,"selfAdjacencyLimit":2147483647,"requirement":""},
          {"namespace":"minecraft","path":"beach","minWidthBlocks":300,"maxWidthBlocks":700,"selfAdjacencyLimit":2147483647,"requirement":"minecraft:ocean >= 1 or minecraft:lukewarm_ocean >= 1"},
          {"namespace":"minecraft","path":"plains","minWidthBlocks":300,"maxWidthBlocks":700,"selfAdjacencyLimit":2147483647,"requirement":"minecraft:beach >= 1 and minecraft:ocean >= 1"}
        ],
        "edges":[
          {"aNamespace":"minecraft","aPath":"beach","bNamespace":"minecraft","bPath":"ocean","blendWidthBlocks":10},
          {"aNamespace":"minecraft","aPath":"beach","bNamespace":"minecraft","bPath":"lukewarm_ocean","blendWidthBlocks":10},
          {"aNamespace":"minecraft","aPath":"beach","bNamespace":"minecraft","bPath":"plains","blendWidthBlocks":10},
          {"aNamespace":"minecraft","aPath":"ocean","bNamespace":"minecraft","bPath":"plains","blendWidthBlocks":10},
          {"aNamespace":"minecraft","aPath":"deep_ocean","bNamespace":"minecraft","bPath":"ocean","blendWidthBlocks":10}
        ],
        "groups":[]}
        """;

    @Test
    void convertsBiomesPairsRequirementsAndBorder() {
        BiomeGraph graph = LegacyGraphImporter.importText(LEGACY);

        assertAll(
            () -> assertEquals(new WidthRange(300, 700), graph.node(BEACH).width()),
            () -> assertEquals(OptionalInt.empty(), graph.node(BEACH).maxWidthBlocks()),
            () -> assertEquals(List.of(new Requirement(List.of(OCEAN, LUKEWARM_OCEAN))), graph.node(BEACH).requirements()),
            () -> assertEquals(List.of(new Requirement(List.of(BEACH)), new Requirement(List.of(OCEAN))), graph.node(PLAINS).requirements()),
            () -> assertEquals(Set.of(OCEAN, DEEP_OCEAN, LUKEWARM_OCEAN), graph.borderNeighbours()),
            () -> assertEquals(5, graph.allowedPairs().size()),
            () -> assertEquals(OptionalInt.of(10), graph.allowedPairs().get(0).blendWidthBlocks())
        );
    }

    @Test
    void beachIsElongatedAndEveryOtherBiomeCompact() {
        BiomeGraph graph = LegacyGraphImporter.importText(LEGACY);

        assertAll(
            () -> assertEquals(new ElongatedShape(1.5), graph.node(BEACH).shape()),
            () -> assertEquals(new CompactShape(1.5), graph.node(PLAINS).shape()),
            () -> assertEquals(new CompactShape(1.5), graph.node(OCEAN).shape())
        );
    }

    @Test
    void rejectsAnEdgeCountOtherThanOne() {
        assertImportRejected(LEGACY.replace("minecraft:lukewarm_ocean >= 1", "minecraft:lukewarm_ocean >= 3"), "minecraft:beach", "requirement");
    }

    @Test
    void rejectsMixedAndOr() {
        assertImportRejected(LEGACY.replace("minecraft:beach >= 1 and minecraft:ocean >= 1",
            "minecraft:beach >= 1 and minecraft:ocean >= 1 or minecraft:lukewarm_ocean >= 1"), "minecraft:plains", "requirement");
    }

    @Test
    void rejectsGroups() {
        assertImportRejected(LEGACY.replace("\"groups\":[]", "\"groups\":[{\"name\":\"oceans\",\"members\":[\"minecraft:ocean\"]}]"), "graph", "groups");
    }

    @Test
    void convertsTheCurrentModpackGraph() throws Exception {
        BiomeGraph graph = LegacyGraphImporter.importFile(Path.of("src/test/resources/legacy/biome-graph.json"));

        assertAll(
            () -> assertEquals(66, graph.biomes().size()),
            () -> assertEquals(443, graph.allowedPairs().size()),
            () -> assertEquals(9, graph.borderNeighbours().size())
        );
    }

    private static void assertImportRejected(String json, String expectedSubject, String expectedField) {
        GraphRuleException error = assertThrows(GraphRuleException.class, () -> LegacyGraphImporter.importText(json));
        assertAll(
            () -> assertTrue(error.getMessage().contains(expectedSubject), error::getMessage),
            () -> assertTrue(error.getMessage().contains(expectedField), error::getMessage)
        );
    }
}
