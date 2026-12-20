package biomegraph.tier1;

import java.util.HashMap;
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
    private final Map<BiomeId, Integer> positions;

    private HexGraph(BiomeGraph graph, Map<BiomeId, HexCountRange> hexCounts, Map<BiomeId, Integer> depths, Map<BiomeId, Integer> positions) {
        this.graph = graph;
        this.hexCounts = hexCounts;
        this.depths = depths;
        this.positions = positions;
    }

    public static HexGraph of(BiomeGraph graph) {
        Map<BiomeId, HexCountRange> hexCounts = new TreeMap<>();
        graph.biomes().forEach(biome -> hexCounts.put(biome.id(), HexUnits.hexCount(biome.width())));
        Map<BiomeId, Integer> positions = new HashMap<>();
        for (int position = 0; position < graph.biomes().size(); position++) {
            positions.put(graph.biomes().get(position).id(), position);
        }
        return new HexGraph(graph, hexCounts, DepthMap.of(graph), positions);
    }

    public BiomeGraph graph() {
        return graph;
    }

    public List<BiomeNode> biomes() {
        return graph.biomes();
    }

    public boolean contains(BiomeId id) {
        return positions.containsKey(id);
    }

    /** The biome's index in {@link #biomes()}; empty for a biome the graph lacks. */
    public OptionalInt position(BiomeId id) {
        Integer position = positions.get(id);
        return position == null ? OptionalInt.empty() : OptionalInt.of(position);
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
