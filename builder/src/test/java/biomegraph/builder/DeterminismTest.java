package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.io.GraphReader;
import biomegraph.io.GraphWriter;
import biomegraph.io.LayoutFile;
import biomegraph.io.LibraryWorlds;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.TurnedLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Hash-ordered collections can change order per JVM, so the same seed is built in two separate processes. */
class DeterminismTest {

    private static final String RADIUS = "5";
    private static final String SEED_COUNT = "4";
    private static final Pattern BUILT_HASH = Pattern.compile("seed (\\d+): .*BUILT ([0-9a-f]{64})");
    private static final String REPAIR_SEED_COUNT = "3";
    private static final int WORLD_RADIUS = 8;
    private static final int WORLD_BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final Pattern GENERATED_HASH = Pattern.compile("seed (\\d+): ([0-9a-f]{64}) in");
    private static final String GENERATED_SEEDS = "4";
    /** Room for the world-creation preset's radius-10 disc. */
    private static final int GENERATED_RADIUS = 12;
    private static final String GENERATED_CHAIN_MOVES = "2000";
    private static final String GENERATED_REPAIR_MOVES = "100";
    private static final String GENERATED_REPAIRS = "2";

    @Test
    void theSameSeedBuildsTheSameWorldInSeparateJvms(@TempDir Path folder) throws Exception {
        Path graphFile = folder.resolve("rule-mix.json");
        GraphWriter.write(BuilderFixtures.RULE_MIX, graphFile);

        List<String> first = builtHashes(runBuildCommand(graphFile));
        List<String> second = builtHashes(runBuildCommand(graphFile));

        assertTrue(!first.isEmpty(), "no seed built, so nothing to compare");
        assertEquals(first, second);
    }

    @Test
    void theSameSeedRepairsTheSameWorldInSeparateJvms(@TempDir Path folder) throws Exception {
        WorldLayout world = RandomLayouts.grow(WORLD_RADIUS, WORLD_BIOMES, WORLD_SEED);
        BiomeGraph loose = WitnessGraphs.loose(world, WORLD_SEED);
        Path graphFile = folder.resolve("edited.json");
        Path worldFile = folder.resolve("world.txt");
        GraphWriter.write(GraphEdits.apply(loose, world, GraphEdits.Kind.FORBID_USED_PAIR, WORLD_SEED), graphFile);
        LayoutFile.write(world, worldFile);

        List<String> first = builtHashes(run(RepairCommand.class, graphFile.toString(), worldFile.toString(), REPAIR_SEED_COUNT));
        List<String> second = builtHashes(run(RepairCommand.class, graphFile.toString(), worldFile.toString(), REPAIR_SEED_COUNT));

        assertTrue(!first.isEmpty(), "no seed repaired, so nothing to compare");
        assertEquals(first, second);
    }

    @Test
    void theSamePlayerSeedGeneratesTheSameWorldInSeparateJvms(@TempDir Path folder) throws Exception {
        WorldLayout world = RandomLayouts.grow(GENERATED_RADIUS, WORLD_BIOMES, WORLD_SEED);
        Path graphFile = folder.resolve("generated.json");
        GraphWriter.write(WitnessGraphs.loose(world, WORLD_SEED), graphFile);
        LibraryWorlds.save(world, graphFile);
        LibraryWorlds.save(TurnedLayouts.turned(world, 1), graphFile);
        HexGraph graph = HexGraph.of(GraphReader.read(graphFile));
        assertEquals(2, LibraryWorlds.check(graph, graphFile).validLayouts().size(), "both library worlds must be valid");
        String[] arguments = {graphFile.toString(), GENERATED_SEEDS, GENERATED_CHAIN_MOVES, GENERATED_REPAIR_MOVES, GENERATED_REPAIRS};

        List<String> first = generatedHashes(run(GenerateCommand.class, arguments));
        List<String> second = generatedHashes(run(GenerateCommand.class, arguments));

        assertEquals(Integer.parseInt(GENERATED_SEEDS), first.size());
        assertEquals(first, second);
        assertTrue(first.stream().map(seedAndHash -> seedAndHash.substring(seedAndHash.indexOf('=') + 1)).distinct().count() > 1,
            "every seed generated the same world: " + first);
    }

    private static List<String> generatedHashes(String output) {
        return GENERATED_HASH.matcher(output).results().map(result -> result.group(1) + "=" + result.group(2)).toList();
    }

    private static String runBuildCommand(Path graphFile) throws IOException, InterruptedException {
        return run(BuildCommand.class, graphFile.toString(), RADIUS, SEED_COUNT,
            Long.toString(BuilderFixtures.SMALL_MAP.coolingMovesPerHex()), Long.toString(BuilderFixtures.SMALL_MAP.reheatMovesPerHex()),
            Integer.toString(BuilderFixtures.SMALL_MAP.reheats()));
    }

    private static String run(Class<?> command, String... arguments) throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> line = new ArrayList<>(List.of(java, "-cp", System.getProperty("java.class.path"), command.getName()));
        line.addAll(List.of(arguments));
        Process process = new ProcessBuilder(line).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        return output;
    }

    private static List<String> builtHashes(String output) {
        Matcher matcher = BUILT_HASH.matcher(output);
        return matcher.results().map(result -> result.group(1) + "=" + result.group(2)).toList();
    }
}
