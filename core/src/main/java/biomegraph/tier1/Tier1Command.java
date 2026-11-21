package biomegraph.tier1;

import java.io.IOException;
import java.nio.file.Path;

import biomegraph.graph.BiomeGraph;
import biomegraph.hex.HexagonMap;
import biomegraph.io.GraphReader;

/** {@code Tier1Command <graph file>}: prints the Tier 1 report; exit code 1 when the graph fails. */
public final class Tier1Command {

    private static final int EXPECTED_ARGUMENTS = 1;
    private static final int FAILURE_EXIT_CODE = 1;

    private Tier1Command() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length != EXPECTED_ARGUMENTS) {
            throw new IllegalArgumentException("usage: Tier1Command <graph file>");
        }
        BiomeGraph graph = GraphReader.read(Path.of(arguments[0]));
        Tier1Report report = StaticChecker.standard().run(graph);
        print(graph, report);
        if (!report.passes()) {
            System.exit(FAILURE_EXIT_CODE);
        }
    }

    private static void print(BiomeGraph graph, Tier1Report report) {
        System.out.println("Tier 1 static checks: " + graph.biomes().size() + " biomes, " + graph.allowedPairs().size() + " allowed pairs");
        report.graphViolations().forEach(violation -> System.out.println("  FAIL " + violation));
        report.radiusViolationsAtCap().forEach(violation -> System.out.println("  FAIL at the search cap " + violation));
        report.lowerBoundRadius().ifPresent(radius -> System.out.println("R_lb = " + radius + " (" + HexagonMap.cellCount(radius) + " hexes)"));
        report.fillRadius().ifPresentOrElse(
            radius -> System.out.println("R at " + Math.round(StaticChecker.DEFAULT_FILL_TARGET * 100) + "% fill = " + radius + " (" + HexagonMap.cellCount(radius) + " hexes)"),
            () -> System.out.println("no radius up to the search cap meets the fill target"));
        System.out.println(report.passes() ? "PASS (necessary conditions only)" : "FAIL");
    }
}
