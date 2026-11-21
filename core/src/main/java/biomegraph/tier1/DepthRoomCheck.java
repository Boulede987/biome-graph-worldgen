package biomegraph.tier1;

import java.util.ArrayList;
import java.util.List;

import biomegraph.hex.HexagonMap;

/** Biomes of depth >= k live in the hexagon shrunk by k - 1 rings, so their minimums must fit there. */
public final class DepthRoomCheck implements RadiusCheck {

    private static final String NAME = "depth-room";

    @Override
    public List<Violation> check(HexGraph graph, int radius) {
        List<Violation> violations = new ArrayList<>();
        for (int depth = 1; depth <= graph.maximumDepth(); depth++) {
            checkLevel(graph, radius, depth, violations);
        }
        return violations;
    }

    private static void checkLevel(HexGraph graph, int radius, int depth, List<Violation> violations) {
        int needed = graph.biomes().stream()
            .filter(biome -> graph.depth(biome.id()).orElse(0) >= depth)
            .mapToInt(biome -> graph.hexCount(biome.id()).min())
            .sum();
        int room = HexagonMap.cellsAtDistanceAtLeast(radius, depth);
        if (needed > room) {
            violations.add(new Violation(NAME, "biomes of depth >= " + depth + " need " + needed + " hexes, radius " + radius
                + " has " + room + " that far inside"));
        }
    }
}
