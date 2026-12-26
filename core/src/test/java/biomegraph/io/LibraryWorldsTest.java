package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.GraphEdits;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.RuleKind;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class LibraryWorldsTest {

    private static final int RADIUS = 6;
    private static final int BIOMES = 5;
    private static final long WORLD_SEED = 4;
    private static final long OTHER_WORLD_SEED = 5;
    private static final long EDIT_SEED = 1;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final BiomeGraph GRAPH = WitnessGraphs.exact(WORLD);

    @Test
    void aGraphKeepsItsWorldsInAFolderNamedAfterIt(@TempDir Path folder) {
        Path graphFile = folder.resolve("coast.json");

        assertEquals(folder.resolve("worlds").resolve("coast").toAbsolutePath(), LibraryWorlds.folderFor(graphFile));
    }

    @Test
    void aFileThatIsNotAGraphHasNoWorldsFolder(@TempDir Path folder) {
        assertThrows(IllegalArgumentException.class, () -> LibraryWorlds.folderFor(folder.resolve("coast.txt")));
    }

    @Test
    void aGraphWithNoLibraryWorldDoesNotShip(@TempDir Path folder) throws IOException {
        LibraryWorldsReport report = LibraryWorlds.check(HexGraph.of(GRAPH), folder.resolve("coast.json"));

        assertTrue(report.worlds().isEmpty());
        assertFalse(report.shippable());
    }

    @Test
    void aLibraryValidWorldMakesTheGraphShippable(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        LibraryWorlds.save(WORLD, graphFile);

        LibraryWorldsReport report = LibraryWorlds.check(HexGraph.of(GRAPH), graphFile);

        assertEquals(1, report.validCount());
        assertTrue(report.shippable());
        assertEquals(List.of(WORLD), report.layouts());
    }

    @Test
    void aWorldTheEditedGraphForbidsIsReportedWithItsBrokenRules(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        LibraryWorlds.save(WORLD, graphFile);
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.FORBID_USED_PAIR, EDIT_SEED);

        LibraryWorldsReport report = LibraryWorlds.check(HexGraph.of(edited), graphFile);

        assertFalse(report.shippable());
        assertFalse(report.worlds().get(0).violations().isEmpty());
    }

    @Test
    void aWorldUsingADeletedBiomeIsReportedInvalidNamingIt(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        LibraryWorlds.save(WORLD, graphFile);
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.REMOVE_BIOME, EDIT_SEED);
        HexGraph editedHexes = HexGraph.of(edited);
        List<BiomeId> removed = GRAPH.biomes().stream().map(BiomeNode::id).filter(id -> !editedHexes.contains(id)).toList();

        LibraryWorldsReport report = LibraryWorlds.check(editedHexes, graphFile);

        assertFalse(report.shippable());
        assertEquals(removed, report.worlds().get(0).violations().stream().map(LayoutViolation::biome).toList());
        assertEquals(List.of(RuleKind.DELETED_BIOME), report.worlds().get(0).violations().stream().map(LayoutViolation::rule).toList());
    }

    @Test
    void aRepairedWorldReplacesTheFileItWasRepairedFrom(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        Path old = LibraryWorlds.save(WORLD, graphFile);
        WorldLayout repaired = RandomLayouts.grow(RADIUS, BIOMES, OTHER_WORLD_SEED);

        Path replacement = LibraryWorlds.replace(old, repaired, graphFile);

        assertFalse(Files.exists(old));
        assertEquals(repaired, LayoutFile.read(replacement));
        assertEquals(List.of(replacement), LibraryWorlds.check(HexGraph.of(GRAPH), graphFile).worlds().stream().map(LibraryWorld::file).toList());
    }

    @Test
    void replacingAWorldWithItselfKeepsItsFile(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        Path old = LibraryWorlds.save(WORLD, graphFile);

        Path replacement = LibraryWorlds.replace(old, WORLD, graphFile);

        assertEquals(old, replacement);
        assertTrue(Files.exists(old));
    }

    @Test
    void replacingAFileOutsideTheGraphsFolderIsRejected(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        Path elsewhere = folder.resolve("stray.txt");
        LayoutFile.write(WORLD, elsewhere);

        assertThrows(IllegalArgumentException.class, () -> LibraryWorlds.replace(elsewhere, WORLD, graphFile));
        assertTrue(Files.exists(elsewhere));
    }

    @Test
    void oneValidWorldAmongInvalidOnesIsEnoughToShip(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        LibraryWorlds.save(WORLD, graphFile);
        LibraryWorlds.save(RandomLayouts.grow(RADIUS, BIOMES, OTHER_WORLD_SEED), graphFile);

        LibraryWorldsReport report = LibraryWorlds.check(HexGraph.of(GRAPH), graphFile);

        assertEquals(2, report.worlds().size());
        assertEquals(1, report.validCount());
        assertTrue(report.shippable());
    }
}
