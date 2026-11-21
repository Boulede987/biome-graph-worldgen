package biomegraph.tier1;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.TreeMap;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;

/** Depth = fewest allowed-pair steps from the border; a biome of depth d lies at least d hexes inside. */
final class DepthMap {

    private static final int BORDER_DEPTH = 0;

    private DepthMap() {
    }

    /** Depth per reachable biome; unreachable biomes are absent. */
    static Map<BiomeId, Integer> of(BiomeGraph graph) {
        Map<BiomeId, Integer> depths = new TreeMap<>();
        depths.put(BiomeGraph.BORDER, BORDER_DEPTH);
        Deque<BiomeId> frontier = new ArrayDeque<>();
        frontier.add(BiomeGraph.BORDER);
        while (!frontier.isEmpty()) {
            visitNeighbours(graph, frontier.removeFirst(), depths, frontier);
        }
        depths.remove(BiomeGraph.BORDER);
        return depths;
    }

    private static void visitNeighbours(BiomeGraph graph, BiomeId biome, Map<BiomeId, Integer> depths, Deque<BiomeId> frontier) {
        int nextDepth = depths.get(biome) + 1;
        for (BiomeId neighbour : graph.allowedNeighbours(biome)) {
            if (depths.putIfAbsent(neighbour, nextDepth) == null) {
                frontier.addLast(neighbour);
            }
        }
    }
}
