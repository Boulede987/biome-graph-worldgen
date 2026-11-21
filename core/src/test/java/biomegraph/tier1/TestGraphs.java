package biomegraph.tier1;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.TreeSet;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.ShapeProfile;
import biomegraph.graph.WidthRange;

/** Small graphs for check tests; {@link #valid()} passes every check at radius {@link #VALID_RADIUS}. */
final class TestGraphs {

    static final BiomeId OCEAN = BiomeId.parse("test:ocean");
    static final BiomeId BEACH = BiomeId.parse("test:beach");
    static final BiomeId PLAINS = BiomeId.parse("test:plains");
    static final int VALID_RADIUS = 6;

    private final List<BiomeNode> biomes = new ArrayList<>();
    private final List<AllowedPair> pairs = new ArrayList<>();
    private final TreeSet<BiomeId> border = new TreeSet<>();

    /** ocean 43..100 hexes on the border, beach 9..49 elongated needing ocean, plains 25..64 inland. */
    static TestGraphs valid() {
        return new TestGraphs()
            .biome(OCEAN, 650, 1000, new CompactShape(1.5))
            .biome(BEACH, 300, 700, new ElongatedShape(1.5), new Requirement(List.of(OCEAN)))
            .biome(PLAINS, 500, 800, new CompactShape(1.5))
            .pair(OCEAN, BEACH)
            .pair(BEACH, PLAINS)
            .border(OCEAN);
    }

    TestGraphs biome(BiomeId id, int minBlocks, int maxBlocks, ShapeProfile shape, Requirement... requirements) {
        biomes.removeIf(biome -> biome.id().equals(id));
        biomes.add(new BiomeNode(id, new WidthRange(minBlocks, maxBlocks), OptionalInt.empty(), shape, List.of(requirements)));
        return this;
    }

    TestGraphs maxWidth(BiomeId id, int blocks) {
        BiomeNode old = biomes.stream().filter(biome -> biome.id().equals(id)).findFirst().orElseThrow();
        biomes.remove(old);
        biomes.add(new BiomeNode(id, old.width(), OptionalInt.of(blocks), old.shape(), old.requirements()));
        return this;
    }

    TestGraphs pair(BiomeId first, BiomeId second) {
        pairs.add(new AllowedPair(first, second, OptionalInt.empty()));
        return this;
    }

    TestGraphs withoutPair(BiomeId first, BiomeId second) {
        AllowedPair removed = new AllowedPair(first, second, OptionalInt.empty());
        pairs.removeIf(pair -> pair.compareTo(removed) == 0);
        return this;
    }

    TestGraphs border(BiomeId... neighbours) {
        border.clear();
        border.addAll(List.of(neighbours));
        return this;
    }

    BiomeGraph graph() {
        return new BiomeGraph(biomes, pairs, border);
    }

    HexGraph hexGraph() {
        return HexGraph.of(graph());
    }
}
