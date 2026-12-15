package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexCountRange;

/** Connected parts carved out of a region, for the moves that create or relocate a region. */
final class RegionParts {

    /** The part never takes the region's last hex. */
    private static final int HEXES_LEFT_BEHIND = 1;
    private static final int SMALLEST_PART = 1;

    private RegionParts() {
    }

    /**
     * A size within the biome's range, clamped so one hex stays behind. When the region is smaller
     * than the biome's minimum, the part is too, and the size cost charges the gap.
     */
    static int partSize(HexCountRange range, int regionSize, SplittableRandom random) {
        int largest = Math.min(Math.max(range.max(), SMALLEST_PART), regionSize - HEXES_LEFT_BEHIND);
        int smallest = Math.min(Math.max(range.min(), SMALLEST_PART), largest);
        return smallest + random.nextInt(largest - smallest + 1);
    }

    /** Hexes of the region in breadth-first order from the start, so every prefix is connected. */
    static List<Integer> partFrom(RegionMap map, int start, int region, int wanted) {
        List<Integer> part = new ArrayList<>(List.of(start));
        boolean[] taken = new boolean[map.hexCount()];
        taken[start] = true;
        for (int index = 0; index < part.size() && part.size() < wanted; index++) {
            takeNeighbours(map, part.get(index), region, wanted, part, taken);
        }
        if (part.size() != wanted) {
            throw new IllegalStateException("region " + region + " of " + map.size(region) + " hexes is cut in pieces: only " + part.size()
                + " of " + wanted + " hexes reached from hex " + start);
        }
        return part;
    }

    /** Flood fill over the region's other hexes, never entering the part. */
    static boolean restStaysConnected(RegionMap map, int region, List<Integer> part) {
        boolean[] blocked = new boolean[map.hexCount()];
        for (int hex : part) {
            blocked[hex] = true;
        }
        List<Integer> rest = map.hexesOf(region).stream().filter(hex -> !blocked[hex]).toList();
        if (rest.isEmpty()) {
            throw new IllegalArgumentException("the part takes all " + part.size() + " hexes of region " + region);
        }
        List<Integer> reached = new ArrayList<>(List.of(rest.get(0)));
        blocked[rest.get(0)] = true;
        for (int index = 0; index < reached.size(); index++) {
            takeNeighbours(map, reached.get(index), region, Integer.MAX_VALUE, reached, blocked);
        }
        return reached.size() == rest.size();
    }

    private static void takeNeighbours(RegionMap map, int hex, int region, int wanted, List<Integer> taken, boolean[] seen) {
        for (int neighbour : map.neighbours(hex)) {
            if (taken.size() < wanted && !seen[neighbour] && map.regionAt(neighbour) == region) {
                seen[neighbour] = true;
                taken.add(neighbour);
            }
        }
    }
}
