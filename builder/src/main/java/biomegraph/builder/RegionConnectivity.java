package biomegraph.builder;

import java.util.Arrays;

/**
 * Whether a hex can leave its region without cutting the region in two or removing a biome.
 * Searches outward from one same-region neighbour until every other one is reached. Holds its own
 * buffers: one instance per search thread.
 */
final class RegionConnectivity {

    private static final int NO_HEX = -1;

    private final int[] visitedStamp;
    private final int[] queue;
    private int stamp;

    RegionConnectivity(int hexCount) {
        this.visitedStamp = new int[hexCount];
        this.queue = new int[hexCount];
    }

    /**
     * True when the region stays connected without this hex; a region's last hex may go only when
     * its biome has another region, so no biome disappears.
     */
    boolean removable(RegionMap map, int hex) {
        int region = map.regionAt(hex);
        if (map.size(region) <= 1) {
            return map.liveRegions(map.biomeOf(region)) > 1;
        }
        int start = NO_HEX;
        int sameNeighbours = 0;
        for (int neighbour : map.neighbours(hex)) {
            if (map.regionAt(neighbour) == region) {
                start = neighbour;
                sameNeighbours++;
            }
        }
        if (sameNeighbours == 0) {
            throw new IllegalStateException("hex " + hex + " has no neighbour in its region " + region + " of " + map.size(region) + " hexes");
        }
        return sameNeighbours == 1 || reachesAll(map, hex, region, start, sameNeighbours);
    }

    private boolean reachesAll(RegionMap map, int removed, int region, int start, int wanted) {
        nextStamp();
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        visitedStamp[start] = stamp;
        visitedStamp[removed] = stamp;
        int found = 0;
        while (head < tail) {
            int hex = queue[head++];
            found += isNeighbour(map, removed, hex) ? 1 : 0;
            if (found == wanted) {
                return true;
            }
            tail = enqueueUnvisited(map, hex, region, tail);
        }
        return false;
    }

    private int enqueueUnvisited(RegionMap map, int hex, int region, int tail) {
        int end = tail;
        for (int neighbour : map.neighbours(hex)) {
            if (visitedStamp[neighbour] != stamp && map.regionAt(neighbour) == region) {
                visitedStamp[neighbour] = stamp;
                queue[end++] = neighbour;
            }
        }
        return end;
    }

    /** Marks from before a wrap would read as current, so they are cleared when the stamp runs out. */
    private void nextStamp() {
        if (stamp == Integer.MAX_VALUE) {
            Arrays.fill(visitedStamp, 0);
            stamp = 0;
        }
        stamp++;
    }

    private static boolean isNeighbour(RegionMap map, int center, int hex) {
        for (int neighbour : map.neighbours(center)) {
            if (neighbour == hex) {
                return true;
            }
        }
        return false;
    }
}
