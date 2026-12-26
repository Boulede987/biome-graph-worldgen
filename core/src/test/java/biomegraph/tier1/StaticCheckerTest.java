package biomegraph.tier1;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ReliefId;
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
    void committedGraphFileIsTheLegacyImportWithPlainsAsSpawnAndTheFirstReliefs() throws Exception {
        BiomeGraph imported = LegacyGraphImporter.importFile(LEGACY_GRAPH);
        Map<BiomeId, List<ReliefId>> reliefs = new HashMap<>();
        imported.biomes().forEach(biome -> reliefs.put(biome.id(), List.of(firstRelief(biome.id()))));
        BiomeGraph committed = new BiomeGraph(imported.biomes(), imported.allowedPairs(), imported.borderNeighbours(), new TreeSet<>(Set.of(PLAINS)), reliefs);

        assertEquals(GraphWriter.write(committed), Files.readString(MOD_GRAPH));
    }

    /** Increment 13: plains rolls, oceans lie flat at y 50, every other biome flat at y 63. */
    private static ReliefId firstRelief(BiomeId biome) {
        if (biome.equals(PLAINS)) {
            return ReliefId.parse("biomegraphworldgen:relief/plains");
        }
        return ReliefId.parse(biome.path().contains("ocean") ? "biomegraphworldgen:relief/flat_ocean" : "biomegraphworldgen:relief/flat");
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
