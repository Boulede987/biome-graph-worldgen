package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.TreeSet;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.ShapeProfile;
import biomegraph.graph.WidthRange;

/** Graph builder for solver tests; widths in blocks, 100 blocks = 1 hex across. */
final class TinyGraphs {

    static final BiomeId SEA = BiomeId.parse("test:sea");
    static final BiomeId SHORE = BiomeId.parse("test:shore");
    static final BiomeId LAND = BiomeId.parse("test:land");
    static final CompactShape LOOSE = new CompactShape(10.0);

    private final List<BiomeNode> biomes = new ArrayList<>();
    private final List<AllowedPair> pairs = new ArrayList<>();
    private final TreeSet<BiomeId> border = new TreeSet<>();

    TinyGraphs biome(BiomeId id, int minBlocks, int maxBlocks) {
        return biome(id, minBlocks, maxBlocks, LOOSE);
    }

    TinyGraphs biome(BiomeId id, int minBlocks, int maxBlocks, ShapeProfile shape, Requirement... requirements) {
        biomes.add(new BiomeNode(id, new WidthRange(minBlocks, maxBlocks), OptionalInt.empty(), shape, List.of(requirements)));
        return this;
    }

    TinyGraphs pair(BiomeId first, BiomeId second) {
        pairs.add(new AllowedPair(first, second, OptionalInt.empty()));
        return this;
    }

    TinyGraphs border(BiomeId... neighbours) {
        border.addAll(List.of(neighbours));
        return this;
    }

    BiomeGraph graph() {
        return new BiomeGraph(biomes, pairs, border);
    }
}
