package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.Deque;

/** Test helper: how many connected pieces a region forms in a map, by flood fill. */
final class Regions {

    private Regions() {
    }

    static int pieces(RegionMap map, int region) {
        boolean[] seen = new boolean[map.hexCount()];
        int pieces = 0;
        for (int hex = 0; hex < seen.length; hex++) {
            if (map.regionAt(hex) == region && !seen[hex]) {
                flood(map, region, hex, seen);
                pieces++;
            }
        }
        return pieces;
    }

    private static void flood(RegionMap map, int region, int start, boolean[] seen) {
        Deque<Integer> frontier = new ArrayDeque<>();
        seen[start] = true;
        frontier.add(start);
        while (!frontier.isEmpty()) {
            for (int neighbour : map.neighbours(frontier.removeFirst())) {
                if (map.regionAt(neighbour) == region && !seen[neighbour]) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                }
            }
        }
    }
}
