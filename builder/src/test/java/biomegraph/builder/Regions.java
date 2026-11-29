package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.Deque;

/** Test helper: how many separate regions a biome forms in a partition, by flood fill. */
final class Regions {

    private Regions() {
    }

    static int count(Partition partition, int biome) {
        boolean[] seen = new boolean[partition.lattice().cellCount()];
        int regions = 0;
        for (int cell = 0; cell < seen.length; cell++) {
            if (partition.biomeAt(cell) == biome && !seen[cell]) {
                flood(partition, biome, cell, seen);
                regions++;
            }
        }
        return regions;
    }

    private static void flood(Partition partition, int biome, int start, boolean[] seen) {
        Deque<Integer> frontier = new ArrayDeque<>();
        seen[start] = true;
        frontier.add(start);
        while (!frontier.isEmpty()) {
            for (int neighbour : partition.lattice().neighbours(frontier.removeFirst())) {
                if (partition.biomeAt(neighbour) == biome && !seen[neighbour]) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                }
            }
        }
    }
}
