package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The connected patches of unclaimed cells, each as its cells in visiting order. */
final class UnclaimedPatches {

    private UnclaimedPatches() {
    }

    static List<List<Integer>> of(Partition partition) {
        boolean[] seen = new boolean[partition.lattice().cellCount()];
        List<List<Integer>> patches = new ArrayList<>();
        for (int cell = 0; cell < seen.length; cell++) {
            if (!seen[cell] && partition.regionAt(cell) == Partition.UNCLAIMED) {
                patches.add(collect(partition, cell, seen));
            }
        }
        return patches;
    }

    private static List<Integer> collect(Partition partition, int start, boolean[] seen) {
        List<Integer> cells = new ArrayList<>();
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        seen[start] = true;
        while (!frontier.isEmpty()) {
            int cell = frontier.removeFirst();
            cells.add(cell);
            for (int neighbour : partition.lattice().neighbours(cell)) {
                if (!seen[neighbour] && partition.regionAt(neighbour) == Partition.UNCLAIMED) {
                    seen[neighbour] = true;
                    frontier.addLast(neighbour);
                }
            }
        }
        return cells;
    }
}
