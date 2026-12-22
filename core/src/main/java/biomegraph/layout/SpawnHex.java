package biomegraph.layout;

import java.util.SortedSet;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Where the player spawns: the hex of an allowed spawn biome nearest the map centre, the first in row order on ties. */
public final class SpawnHex {

    private static final int NONE = -1;

    private SpawnHex() {
    }

    public static int of(HexGraph graph, WorldLayout world) {
        SortedSet<BiomeId> spawnBiomes = graph.graph().spawnBiomes();
        if (spawnBiomes.isEmpty()) {
            throw new IllegalArgumentException("the graph allows no spawn biome; mark at least one biome with \"spawn\": true");
        }
        HexLattice lattice = HexLattice.of(world.radius());
        int centre = lattice.cellAt(0, 0);
        int best = NONE;
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            best = nearer(lattice, centre, best, spawnBiomes.contains(world.biomeByCell().get(cell)) ? cell : NONE);
        }
        if (best == NONE) {
            throw new IllegalArgumentException("the world (" + LayoutHash.of(world) + ") has no hex of a spawn biome " + spawnBiomes);
        }
        return best;
    }

    /** The candidate replaces the best only when strictly nearer the centre, so the first cell wins ties. */
    private static int nearer(HexLattice lattice, int centre, int best, int candidate) {
        if (candidate == NONE) {
            return best;
        }
        return best == NONE || lattice.distance(candidate, centre) < lattice.distance(best, centre) ? candidate : best;
    }
}
