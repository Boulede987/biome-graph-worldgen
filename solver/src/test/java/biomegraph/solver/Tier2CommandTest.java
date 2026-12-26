package biomegraph.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.GraphEdits;
import biomegraph.hex.HexLattice;
import biomegraph.io.GraphReader;
import biomegraph.io.GraphWriter;
import biomegraph.io.LibraryWorld;
import biomegraph.io.LibraryWorlds;
import biomegraph.io.LibraryWorldsReport;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.TurnedLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Runs the real repair and build on small loose graphs, which finish in well under a second; the timeout guards a hang. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class Tier2CommandTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 3;
    private static final int ONE_TURN = 1;
    private static final String THREADS = "2";
    private static final String BUILD_SECONDS = "20";
    private static final int SUCCESS_EXIT_CODE = 0;
    private static final BiomeId GONE = BiomeId.parse("test:gone");

    @Test
    void everyLibraryWorldUsingADeletedBiomeIsRepairedInPlace(@TempDir Path folder) throws IOException {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
        BiomeGraph loose = WitnessGraphs.loose(world, WORLD_SEED);
        Path graphFile = folder.resolve("coast.json");
        Path first = LibraryWorlds.save(world, graphFile);
        Path second = LibraryWorlds.save(TurnedLayouts.turned(world, ONE_TURN), graphFile);
        GraphWriter.write(GraphEdits.apply(loose, world, GraphEdits.Kind.REMOVE_BIOME, WORLD_SEED), graphFile);

        int exitCode = run(graphFile);

        LibraryWorldsReport after = check(graphFile);
        assertEquals(SUCCESS_EXIT_CODE, exitCode);
        assertEquals(List.of(true, true), after.worlds().stream().map(LibraryWorld::valid).toList());
        assertFalse(Files.exists(first), "the first world's old file is still there");
        assertFalse(Files.exists(second), "the second world's old file is still there");
    }

    @Test
    void aWorldWithNoBiomeLeftIsDeletedAndAWorldOfItsRadiusBuiltInstead(@TempDir Path folder) throws IOException {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
        Path graphFile = folder.resolve("coast.json");
        Path allGone = LibraryWorlds.save(new WorldLayout(RADIUS, Collections.nCopies(HexLattice.of(RADIUS).cellCount(), GONE)), graphFile);
        GraphWriter.write(WitnessGraphs.loose(world, WORLD_SEED), graphFile);

        int exitCode = run(graphFile);

        LibraryWorldsReport after = check(graphFile);
        assertEquals(SUCCESS_EXIT_CODE, exitCode);
        assertFalse(Files.exists(allGone), "the world of deleted biomes is still there");
        assertEquals(List.of(true), after.worlds().stream().map(LibraryWorld::valid).toList());
        assertTrue(after.worlds().stream().allMatch(saved -> saved.layout().radius() == RADIUS));
    }

    private static int run(Path graphFile) throws IOException {
        return Tier2Command.run(new String[] {graphFile.toString(), Integer.toString(RADIUS), THREADS, BUILD_SECONDS});
    }

    private static LibraryWorldsReport check(Path graphFile) throws IOException {
        return LibraryWorlds.check(HexGraph.of(GraphReader.read(graphFile)), graphFile);
    }
}
