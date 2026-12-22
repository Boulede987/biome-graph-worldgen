package biomegraph.graph;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * The biome constraint graph. {@link #BORDER} is the built-in endless ocean outside the map: it has
 * no node, and the biomes allowed beside it are {@code borderNeighbours}. A player may spawn in the
 * {@code spawnBiomes}; a graph without any is valid for editing, but the mod cannot place a player.
 */
public final class BiomeGraph {

    public static final BiomeId BORDER = new BiomeId("biomegraph", "border_deep_ocean");

    private final List<BiomeNode> biomes;
    private final List<AllowedPair> allowedPairs;
    private final SortedSet<BiomeId> borderNeighbours;
    private final SortedSet<BiomeId> spawnBiomes;
    private final Map<BiomeId, BiomeNode> nodesById;
    private final Map<BiomeId, SortedSet<BiomeId>> neighbourIndex;

    public BiomeGraph(List<BiomeNode> biomes, List<AllowedPair> allowedPairs, SortedSet<BiomeId> borderNeighbours) {
        this(biomes, allowedPairs, borderNeighbours, Collections.emptySortedSet());
    }

    public BiomeGraph(List<BiomeNode> biomes, List<AllowedPair> allowedPairs, SortedSet<BiomeId> borderNeighbours, SortedSet<BiomeId> spawnBiomes) {
        this.biomes = biomes.stream().sorted((left, right) -> left.id().compareTo(right.id())).toList();
        this.allowedPairs = allowedPairs.stream().sorted().toList();
        this.borderNeighbours = Collections.unmodifiableSortedSet(new TreeSet<>(borderNeighbours));
        this.spawnBiomes = Collections.unmodifiableSortedSet(new TreeSet<>(spawnBiomes));
        GraphIntegrity.check(this.biomes, this.allowedPairs, this.borderNeighbours, this.spawnBiomes);
        this.nodesById = indexNodes(this.biomes);
        this.neighbourIndex = indexNeighbours(this.allowedPairs, this.borderNeighbours);
    }

    public List<BiomeNode> biomes() {
        return biomes;
    }

    public List<AllowedPair> allowedPairs() {
        return allowedPairs;
    }

    public SortedSet<BiomeId> borderNeighbours() {
        return borderNeighbours;
    }

    public SortedSet<BiomeId> spawnBiomes() {
        return spawnBiomes;
    }

    public BiomeNode node(BiomeId id) {
        BiomeNode node = nodesById.get(id);
        if (node == null) {
            throw new IllegalArgumentException("no biome " + id + " in the graph");
        }
        return node;
    }

    /** Biomes allowed beside {@code id}, {@link #BORDER} included when {@code id} may sit on the map edge. */
    public SortedSet<BiomeId> allowedNeighbours(BiomeId id) {
        return neighbourIndex.getOrDefault(id, Collections.emptySortedSet());
    }

    private static Map<BiomeId, BiomeNode> indexNodes(List<BiomeNode> biomes) {
        Map<BiomeId, BiomeNode> nodes = new TreeMap<>();
        biomes.forEach(biome -> nodes.put(biome.id(), biome));
        return Collections.unmodifiableMap(nodes);
    }

    private static Map<BiomeId, SortedSet<BiomeId>> indexNeighbours(List<AllowedPair> allowedPairs, SortedSet<BiomeId> borderNeighbours) {
        Map<BiomeId, SortedSet<BiomeId>> index = new TreeMap<>();
        allowedPairs.forEach(pair -> link(index, pair.first(), pair.second()));
        borderNeighbours.forEach(neighbour -> link(index, BORDER, neighbour));
        index.replaceAll((biome, neighbours) -> Collections.unmodifiableSortedSet(neighbours));
        return Collections.unmodifiableMap(index);
    }

    private static void link(Map<BiomeId, SortedSet<BiomeId>> index, BiomeId first, BiomeId second) {
        index.computeIfAbsent(first, key -> new TreeSet<>()).add(second);
        index.computeIfAbsent(second, key -> new TreeSet<>()).add(first);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BiomeGraph graph
            && biomes.equals(graph.biomes)
            && allowedPairs.equals(graph.allowedPairs)
            && borderNeighbours.equals(graph.borderNeighbours)
            && spawnBiomes.equals(graph.spawnBiomes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(biomes, allowedPairs, borderNeighbours, spawnBiomes);
    }

    @Override
    public String toString() {
        return "BiomeGraph[" + biomes.size() + " biomes, " + allowedPairs.size() + " allowed pairs, border " + borderNeighbours + ", spawn " + spawnBiomes + "]";
    }
}
