package biomegraph.tier1;

import java.util.List;
import java.util.SortedSet;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexagonMap;

/**
 * The border ring is a closed loop of border biomes. Two regions of one biome never touch, so the
 * loop needs two border biomes allowed side by side, or one region big enough for the whole ring.
 */
public final class BorderLoopCheck implements RadiusCheck {

    private static final String NAME = "border-loop";

    @Override
    public List<Violation> check(HexGraph graph, int radius) {
        SortedSet<BiomeId> borderBiomes = graph.graph().borderNeighbours();
        int ring = HexagonMap.borderRingSize(radius);
        if (twoMayAlternate(graph, borderBiomes) || oneHoldsTheRing(graph, borderBiomes, ring)) {
            return List.of();
        }
        return List.of(new Violation(NAME, "the " + ring + "-hex border ring at radius " + radius + " cannot close: no two of "
            + borderBiomes + " may touch and none has a region of " + ring + " hexes"));
    }

    private static boolean twoMayAlternate(HexGraph graph, SortedSet<BiomeId> borderBiomes) {
        return borderBiomes.stream().anyMatch(biome -> graph.graph().allowedNeighbours(biome).stream().anyMatch(borderBiomes::contains));
    }

    private static boolean oneHoldsTheRing(HexGraph graph, SortedSet<BiomeId> borderBiomes, int ring) {
        return borderBiomes.stream().anyMatch(biome -> graph.hexCount(biome).max() >= ring);
    }
}
