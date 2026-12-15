package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class SavedWorldsTest {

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

        assertEquals(folder.resolve("worlds").resolve("coast").toAbsolutePath(), SavedWorlds.folderFor(graphFile));
    }

    @Test
    void aFileThatIsNotAGraphHasNoWorldsFolder(@TempDir Path folder) {
        assertThrows(IllegalArgumentException.class, () -> SavedWorlds.folderFor(folder.resolve("coast.txt")));
    }

    @Test
    void aGraphWithNoSavedWorldDoesNotShip(@TempDir Path folder) throws IOException {
        SavedWorldsReport report = SavedWorlds.check(HexGraph.of(GRAPH), folder.resolve("coast.json"));

        assertTrue(report.worlds().isEmpty());
        assertFalse(report.shippable());
    }

    @Test
    void aSavedValidWorldMakesTheGraphShippable(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        SavedWorlds.save(WORLD, graphFile);

        SavedWorldsReport report = SavedWorlds.check(HexGraph.of(GRAPH), graphFile);

        assertEquals(1, report.validCount());
        assertTrue(report.shippable());
        assertEquals(List.of(WORLD), report.layouts());
    }

    @Test
    void aWorldTheEditedGraphForbidsIsReportedWithItsBrokenRules(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        SavedWorlds.save(WORLD, graphFile);
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.FORBID_USED_PAIR, EDIT_SEED);

        SavedWorldsReport report = SavedWorlds.check(HexGraph.of(edited), graphFile);

        assertFalse(report.shippable());
        assertFalse(report.worlds().get(0).violations().isEmpty());
    }

    @Test
    void oneValidWorldAmongInvalidOnesIsEnoughToShip(@TempDir Path folder) throws IOException {
        Path graphFile = folder.resolve("coast.json");
        SavedWorlds.save(WORLD, graphFile);
        SavedWorlds.save(RandomLayouts.grow(RADIUS, BIOMES, OTHER_WORLD_SEED), graphFile);

        SavedWorldsReport report = SavedWorlds.check(HexGraph.of(GRAPH), graphFile);

        assertEquals(2, report.worlds().size());
        assertEquals(1, report.validCount());
        assertTrue(report.shippable());
    }
}
