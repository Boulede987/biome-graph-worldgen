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
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ReliefId;
import biomegraph.graph.WidthRange;
import biomegraph.io.GraphReader;
import biomegraph.io.GraphWriter;
import biomegraph.io.LegacyGraphImporter;

class StaticCheckerTest {

    private static final Path LEGACY_GRAPH = Path.of("src/test/resources/legacy/biome-graph.json");
    private static final Path MOD_GRAPH = Path.of("../graphs/biome-graph.json");
    private static final BiomeId PLAINS = BiomeId.parse("minecraft:plains");
    private static final Set<BiomeId> PEAK_BIOMES = Set.of(BiomeId.parse("minecraft:jagged_peaks"), BiomeId.parse("minecraft:frozen_peaks"),
        BiomeId.parse("minecraft:stony_peaks"));
    private static final Set<BiomeId> SLOPE_BIOMES = Set.of(BiomeId.parse("minecraft:snowy_slopes"), BiomeId.parse("minecraft:grove"));
    private static final BiomeId PLATEAU_BIOME = BiomeId.parse("minecraft:meadow");
    /** Widened after the import (user): deserts read smaller than the badlands around them, stony and frozen peaks too small. */
    private static final Map<BiomeId, WidthRange> WIDTHS_SINCE_IMPORT = Map.of(
        BiomeId.parse("minecraft:desert"), new WidthRange(1000, 1500),
        BiomeId.parse("minecraft:stony_peaks"), new WidthRange(500, 900),
        BiomeId.parse("minecraft:frozen_peaks"), new WidthRange(500, 900));
    private static final ReliefId PLAINS_RELIEF = relief("plains");
    private static final ReliefId PEAKS_RELIEF = relief("peaks");
    private static final ReliefId SLOPES_RELIEF = relief("slopes");
    private static final ReliefId PLATEAU_RELIEF = relief("plateau");
    private static final ReliefId FLAT_RELIEF = relief("flat");
    private static final ReliefId FLAT_OCEAN_RELIEF = relief("flat_ocean");

    @Test
    void currentModpackGraphPassesWithTheExpectedRadii() throws Exception {
        Tier1Report report = StaticChecker.standard().run(GraphReader.read(MOD_GRAPH));

        assertAll(
            () -> assertEquals(List.of(), report.graphViolations()),
            () -> assertEquals(OptionalInt.of(24), report.lowerBoundRadius()),
            () -> assertEquals(OptionalInt.of(31), report.fillRadius()),
            () -> assertTrue(report.passes())
        );
    }

    @Test
    void committedGraphFileIsTheLegacyImportWithPlainsAsSpawnTheFirstReliefsAndTheWidenedBiomes() throws Exception {
        BiomeGraph imported = LegacyGraphImporter.importFile(LEGACY_GRAPH);
        Map<BiomeId, List<ReliefId>> reliefs = new HashMap<>();
        imported.biomes().forEach(biome -> reliefs.put(biome.id(), List.of(firstRelief(biome.id()))));
        List<BiomeNode> biomes = imported.biomes().stream().map(StaticCheckerTest::widenedSinceImport).toList();
        BiomeGraph committed = new BiomeGraph(biomes, imported.allowedPairs(), imported.borderNeighbours(), new TreeSet<>(Set.of(PLAINS)), reliefs);

        assertEquals(GraphWriter.write(committed), Files.readString(MOD_GRAPH));
    }

    @Test
    void theModpackGraphGivesEachMountainBiomeItsRelief() throws Exception {
        BiomeGraph graph = GraphReader.read(MOD_GRAPH);

        assertAll(
            () -> assertEquals(List.of(PLAINS_RELIEF), graph.reliefsOf(PLAINS)),
            () -> assertEquals(List.of(PEAKS_RELIEF), graph.reliefsOf(BiomeId.parse("minecraft:frozen_peaks"))),
            () -> assertEquals(List.of(SLOPES_RELIEF), graph.reliefsOf(BiomeId.parse("minecraft:snowy_slopes"))),
            () -> assertEquals(List.of(PLATEAU_RELIEF), graph.reliefsOf(PLATEAU_BIOME)),
            () -> assertEquals(List.of(FLAT_OCEAN_RELIEF), graph.reliefsOf(BiomeId.parse("minecraft:deep_ocean"))),
            () -> assertEquals(List.of(FLAT_RELIEF), graph.reliefsOf(BiomeId.parse("minecraft:desert")))
        );
    }

    private static BiomeNode widenedSinceImport(BiomeNode biome) {
        WidthRange width = WIDTHS_SINCE_IMPORT.getOrDefault(biome.id(), biome.width());
        return new BiomeNode(biome.id(), width, biome.maxWidthBlocks(), biome.shape(), biome.requirements());
    }

    /** Oceans lie flat at y 50, every other biome without a relief of its own flat at y 63. */
    private static ReliefId firstRelief(BiomeId biome) {
        if (biome.equals(PLAINS)) {
            return PLAINS_RELIEF;
        }
        if (PEAK_BIOMES.contains(biome)) {
            return PEAKS_RELIEF;
        }
        if (SLOPE_BIOMES.contains(biome)) {
            return SLOPES_RELIEF;
        }
        if (PLATEAU_BIOME.equals(biome)) {
            return PLATEAU_RELIEF;
        }
        return biome.path().contains("ocean") ? FLAT_OCEAN_RELIEF : FLAT_RELIEF;
    }

    private static ReliefId relief(String name) {
        return ReliefId.parse("biomegraphworldgen:relief/" + name);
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
