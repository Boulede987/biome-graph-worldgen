package biomegraph.tier1;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.io.GraphReader;
import biomegraph.io.GraphWriter;
import biomegraph.io.LegacyGraphImporter;

class StaticCheckerTest {

    private static final Path LEGACY_GRAPH = Path.of("src/test/resources/legacy/biome-graph.json");
    private static final Path MOD_GRAPH = Path.of("../graphs/biome-graph.json");
    private static final BiomeId PLAINS = BiomeId.parse("minecraft:plains");

    @Test
    void currentModpackGraphPassesWithTheExpectedRadii() throws Exception {
        Tier1Report report = StaticChecker.standard().run(GraphReader.read(MOD_GRAPH));

        assertAll(
            () -> assertEquals(List.of(), report.graphViolations()),
            () -> assertEquals(OptionalInt.of(23), report.lowerBoundRadius()),
            () -> assertEquals(OptionalInt.of(30), report.fillRadius()),
            () -> assertTrue(report.passes())
        );
    }

    @Test
    void committedGraphFileIsTheLegacyImportWithPlainsAsSpawn() throws Exception {
        BiomeGraph imported = LegacyGraphImporter.importFile(LEGACY_GRAPH);
        BiomeGraph withSpawn = new BiomeGraph(imported.biomes(), imported.allowedPairs(), imported.borderNeighbours(), new TreeSet<>(Set.of(PLAINS)));

        assertEquals(GraphWriter.write(withSpawn), Files.readString(MOD_GRAPH));
    }

    @Test
    void reportsGraphViolationsAndFailsTheGraph() {
        BiomeGraph broken = TestGraphs.valid().biome(TestGraphs.PLAINS, 110, 140, new CompactShape(1.5)).graph();

        Tier1Report report = StaticChecker.standard().run(broken);

        assertAll(
            () -> assertEquals(1, report.graphViolations().size()),
            () -> assertFalse(report.passes())
        );
    }

    @Test
    void reportsWhyNoRadiusPassesUpToTheCap() {
        BiomeGraph tooBig = TestGraphs.valid().graph();

        Tier1Report report = new StaticChecker(3, 0.6).run(tooBig);

        assertAll(
            () -> assertEquals(OptionalInt.empty(), report.lowerBoundRadius()),
            () -> assertFalse(report.radiusViolationsAtCap().isEmpty()),
            () -> assertFalse(report.passes())
        );
    }
}
