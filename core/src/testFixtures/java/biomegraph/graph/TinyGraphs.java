package biomegraph.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.TreeSet;

/** Graph builder for tests; widths in blocks, 100 blocks = 1 hex across. */
public final class TinyGraphs {

    public static final BiomeId SEA = BiomeId.parse("test:sea");
    public static final BiomeId SHORE = BiomeId.parse("test:shore");
    public static final BiomeId LAND = BiomeId.parse("test:land");
    public static final BiomeId HILLS = BiomeId.parse("test:hills");
    public static final CompactShape LOOSE = new CompactShape(10.0);

    private final List<BiomeNode> biomes = new ArrayList<>();
    private final List<AllowedPair> pairs = new ArrayList<>();
    private final TreeSet<BiomeId> border = new TreeSet<>();
    private final TreeSet<BiomeId> spawn = new TreeSet<>();

    public TinyGraphs biome(BiomeId id, int minBlocks, int maxBlocks) {
        return biome(id, minBlocks, maxBlocks, LOOSE);
    }

    public TinyGraphs biome(BiomeId id, int minBlocks, int maxBlocks, ShapeProfile shape, Requirement... requirements) {
        biomes.add(new BiomeNode(id, new WidthRange(minBlocks, maxBlocks), OptionalInt.empty(), shape, List.of(requirements)));
        return this;
    }

    public TinyGraphs pair(BiomeId first, BiomeId second) {
        pairs.add(new AllowedPair(first, second, OptionalInt.empty()));
        return this;
    }

    public TinyGraphs border(BiomeId... neighbours) {
        border.addAll(List.of(neighbours));
        return this;
    }

    public TinyGraphs spawn(BiomeId... spawnBiomes) {
        spawn.addAll(List.of(spawnBiomes));
        return this;
    }

    public BiomeGraph graph() {
        return new BiomeGraph(biomes, pairs, border, spawn);
    }
}
