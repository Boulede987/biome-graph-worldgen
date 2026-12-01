package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.Deque;

/** Test helper: how many connected pieces a region forms in a partition, by flood fill. */
final class Regions {

    private Regions() {
    }

    static int count(Partition partition, int region) {
        boolean[] seen = new boolean[partition.lattice().cellCount()];
        int pieces = 0;
        for (int cell = 0; cell < seen.length; cell++) {
            if (partition.regionAt(cell) == region && !seen[cell]) {
                flood(partition, region, cell, seen);
                pieces++;
            }
        }
        return pieces;
    }

    private static void flood(Partition partition, int region, int start, boolean[] seen) {
        Deque<Integer> frontier = new ArrayDeque<>();
        seen[start] = true;
        frontier.add(start);
        while (!frontier.isEmpty()) {
            for (int neighbour : partition.lattice().neighbours(frontier.removeFirst())) {
                if (partition.regionAt(neighbour) == region && !seen[neighbour]) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                }
            }
        }
    }
}
