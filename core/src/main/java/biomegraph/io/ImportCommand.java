package biomegraph.io;

import java.io.IOException;
import java.nio.file.Path;

import biomegraph.graph.BiomeGraph;

/** {@code ImportCommand <old biome-graph.json> <new graph file>}: one-time conversion of a mineutze-worldgen graph. */
public final class ImportCommand {

    private static final int EXPECTED_ARGUMENTS = 2;

    private ImportCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length != EXPECTED_ARGUMENTS) {
            throw new IllegalArgumentException("usage: ImportCommand <old biome-graph.json> <new graph file>");
        }
        BiomeGraph graph = LegacyGraphImporter.importFile(Path.of(arguments[0]));
        GraphWriter.write(graph, Path.of(arguments[1]));
        System.out.println("Imported " + graph.biomes().size() + " biomes, " + graph.allowedPairs().size()
            + " allowed pairs, " + graph.borderNeighbours().size() + " border neighbours into " + arguments[1]);
    }
}
