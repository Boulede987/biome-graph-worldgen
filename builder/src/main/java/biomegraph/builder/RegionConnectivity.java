package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.Deque;

import biomegraph.hex.HexLattice;

/** Whether a claimed cell can leave its region without emptying it or cutting it in two. */
final class RegionConnectivity {

    private RegionConnectivity() {
    }

    static boolean removable(Partition partition, int cell) {
        int region = partition.regionAt(cell);
        if (partition.size(region) <= 1) {
            return false;
        }
        int start = Partition.UNCLAIMED;
        int sameNeighbours = 0;
        for (int neighbour : partition.lattice().neighbours(cell)) {
            if (partition.regionAt(neighbour) == region) {
                start = neighbour;
                sameNeighbours++;
            }
        }
        return sameNeighbours <= 1 || reachableWithout(partition, cell, start) == partition.size(region) - 1;
    }

    private static int reachableWithout(Partition partition, int removed, int start) {
        HexLattice lattice = partition.lattice();
        int region = partition.regionAt(start);
        boolean[] seen = new boolean[lattice.cellCount()];
        seen[removed] = true;
        seen[start] = true;
        Deque<Integer> frontier = new ArrayDeque<>();
        frontier.add(start);
        int reached = 1;
        while (!frontier.isEmpty()) {
            for (int neighbour : lattice.neighbours(frontier.removeFirst())) {
                if (!seen[neighbour] && partition.regionAt(neighbour) == region) {
                    seen[neighbour] = true;
                    frontier.add(neighbour);
                    reached++;
                }
            }
        }
        return reached;
    }
}
