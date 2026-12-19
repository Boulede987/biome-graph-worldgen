package biomegraph.layout;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/** Regions of a world: connected cells of one biome, numbered from 0 in the order of their first cell. */
public final class LayoutRegions {

    private static final int UNSEEN = -1;

    private final int[] regionOfCell;
    private final int regionCount;

    private LayoutRegions(int[] regionOfCell, int regionCount) {
        this.regionOfCell = regionOfCell;
        this.regionCount = regionCount;
    }

    public static LayoutRegions of(WorldLayout layout, HexLattice lattice) {
        if (lattice.cellCount() != layout.biomeByCell().size()) {
            throw new IllegalArgumentException("a radius-" + lattice.radius() + " lattice has " + lattice.cellCount() + " cells, the world has "
                + layout.biomeByCell().size());
        }
        int[] regionOfCell = new int[lattice.cellCount()];
        Arrays.fill(regionOfCell, UNSEEN);
        int regionCount = 0;
        for (int cell = 0; cell < regionOfCell.length; cell++) {
            if (regionOfCell[cell] == UNSEEN) {
                flood(layout.biomeByCell(), lattice, cell, regionCount, regionOfCell);
                regionCount++;
            }
        }
        return new LayoutRegions(regionOfCell, regionCount);
    }

    public int regionOf(int cell) {
        return regionOfCell[cell];
    }

    public int regionCount() {
        return regionCount;
    }

    private static void flood(List<BiomeId> biomes, HexLattice lattice, int start, int region, int[] regionOfCell) {
        Deque<Integer> pending = new ArrayDeque<>();
        pending.push(start);
        regionOfCell[start] = region;
        while (!pending.isEmpty()) {
            claimSameBiomeNeighbours(biomes, lattice, pending.pop(), region, regionOfCell, pending);
        }
    }

    private static void claimSameBiomeNeighbours(List<BiomeId> biomes, HexLattice lattice, int cell, int region, int[] regionOfCell,
                                                 Deque<Integer> pending) {
        for (int neighbour : lattice.neighbours(cell)) {
            if (regionOfCell[neighbour] == UNSEEN && biomes.get(neighbour).equals(biomes.get(cell))) {
                regionOfCell[neighbour] = region;
                pending.push(neighbour);
            }
        }
    }
}
