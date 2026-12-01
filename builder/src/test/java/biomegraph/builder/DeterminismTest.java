package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.io.GraphWriter;

/** Hash-ordered collections can change order per JVM, so the same seed is built in two separate processes. */
class DeterminismTest {

    private static final String RADIUS = "5";
    private static final String SEED_COUNT = "4";
    private static final Pattern BUILT_HASH = Pattern.compile("seed (\\d+): .*BUILT ([0-9a-f]{64})");

    @Test
    void theSameSeedBuildsTheSameWorldInSeparateJvms(@TempDir Path folder) throws Exception {
        Path graphFile = folder.resolve("trio.json");
        GraphWriter.write(BuilderFixtures.TRIO, graphFile);

        List<String> first = builtHashes(runBuildCommand(graphFile));
        List<String> second = builtHashes(runBuildCommand(graphFile));

        assertTrue(!first.isEmpty(), "no seed built, so nothing to compare");
        assertEquals(first, second);
    }

    private static String runBuildCommand(Path graphFile) throws IOException, InterruptedException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), BuildCommand.class.getName(),
            graphFile.toString(), RADIUS, SEED_COUNT,
            Long.toString(BuilderFixtures.WITH_COPIES.placementSteps()), Long.toString(BuilderFixtures.WITH_COPIES.repairSteps()),
            Double.toString(BuilderFixtures.WITH_COPIES.copyFill()))
            .redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        return output;
    }

    private static List<String> builtHashes(String output) {
        Matcher matcher = BUILT_HASH.matcher(output);
        return matcher.results().map(result -> result.group(1) + "=" + result.group(2)).toList();
    }
}
