package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import biomegraph.hex.HexLattice;

/**
 * Stage 3c, ruin and recreate: releases the claimed cells within a radius of every remaining hole,
 * nearest first, so growth, filling and repair can lay the area out afresh. A cell is released only
 * if its region keeps another cell and stays in one piece.
 */
final class HoleClearing {

    private HoleClearing() {
    }

    /** Returns the number of cells released. */
    static int clear(Partition partition, int radius) {
        int released = 0;
        for (int cell : claimedNearHoles(partition, radius)) {
            if (RegionConnectivity.removable(partition, cell)) {
                partition.clear(cell);
                released++;
            }
        }
        return released;
    }

    /** Claimed cells at most radius steps from an unclaimed one, by distance (breadth-first from every unclaimed cell). */
    private static List<Integer> claimedNearHoles(Partition partition, int radius) {
        HexLattice lattice = partition.lattice();
        int[] distance = new int[lattice.cellCount()];
        Arrays.fill(distance, -1);
        Deque<Integer> frontier = new ArrayDeque<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (partition.regionAt(cell) == Partition.UNCLAIMED) {
                distance[cell] = 0;
                frontier.add(cell);
            }
        }
        List<Integer> claimed = new ArrayList<>();
        while (!frontier.isEmpty()) {
            int cell = frontier.removeFirst();
            if (distance[cell] > 0) {
                claimed.add(cell);
            }
            if (distance[cell] < radius) {
                for (int neighbour : lattice.neighbours(cell)) {
                    if (distance[neighbour] < 0) {
                        distance[neighbour] = distance[cell] + 1;
                        frontier.add(neighbour);
                    }
                }
            }
        }
        return claimed;
    }
}
