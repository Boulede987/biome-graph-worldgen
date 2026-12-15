package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import biomegraph.io.GraphReader;
import biomegraph.io.SavedWorld;
import biomegraph.io.SavedWorlds;
import biomegraph.io.SavedWorldsReport;
import biomegraph.tier1.HexGraph;

/** The current graph ships only with at least one saved valid world; each saved world is a repair start, so each must stay valid. */
class CurrentGraphShipsTest {

    /** Gradle runs a module's tests from the module folder, one level below the project. */
    private static final Path GRAPH_FILE = Path.of(System.getProperty("user.dir")).resolveSibling("graphs").resolve("biome-graph.json");

    @Test
    void everySavedWorldOfTheCurrentGraphIsValid() throws IOException {
        SavedWorldsReport report = check();

        assertTrue(report.shippable(), "no saved valid world in " + report.folder());
        for (SavedWorld world : report.worlds()) {
            assertTrue(world.valid(), world.file() + " breaks " + world.violations());
        }
    }

    private static SavedWorldsReport check() throws IOException {
        assertTrue(Files.isRegularFile(GRAPH_FILE), "no graph at " + GRAPH_FILE);
        return SavedWorlds.check(HexGraph.of(GraphReader.read(GRAPH_FILE)), GRAPH_FILE);
    }
}
