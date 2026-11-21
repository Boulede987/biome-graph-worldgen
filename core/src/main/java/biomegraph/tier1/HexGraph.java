package biomegraph.tier1;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexUnits;

/** The graph in hex units, with each biome's depth: what every Tier 1 check reads. */
public final class HexGraph {

    private final BiomeGraph graph;
    private final Map<BiomeId, HexCountRange> hexCounts;
    private final Map<BiomeId, Integer> depths;

    private HexGraph(BiomeGraph graph, Map<BiomeId, HexCountRange> hexCounts, Map<BiomeId, Integer> depths) {
        this.graph = graph;
        this.hexCounts = hexCounts;
        this.depths = depths;
    }

    public static HexGraph of(BiomeGraph graph) {
        Map<BiomeId, HexCountRange> hexCounts = new TreeMap<>();
        graph.biomes().forEach(biome -> hexCounts.put(biome.id(), HexUnits.hexCount(biome.width())));
        return new HexGraph(graph, hexCounts, DepthMap.of(graph));
    }

    public BiomeGraph graph() {
        return graph;
    }

    public List<BiomeNode> biomes() {
        return graph.biomes();
    }

    public HexCountRange hexCount(BiomeId id) {
        HexCountRange range = hexCounts.get(id);
        if (range == null) {
            throw new IllegalArgumentException("no biome " + id + " in the graph");
        }
        return range;
    }

    public OptionalInt depth(BiomeId id) {
        Integer depth = depths.get(id);
        return depth == null ? OptionalInt.empty() : OptionalInt.of(depth);
    }

    /** Hexes needed when every biome appears once at its minimum size. */
    public int minimumHexTotal() {
        return biomes().stream().mapToInt(biome -> hexCount(biome.id()).min()).sum();
    }

    public int maximumDepth() {
        return depths.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }
}
