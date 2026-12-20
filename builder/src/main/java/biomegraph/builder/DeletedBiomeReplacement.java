package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Before a repair, the hexes of biomes deleted from the graph get a biome it still has. Each patch
 * takes, as a whole, the biome sharing the most edges with it, ties in graph order: a neighbour's
 * biome may already touch the rest of the patch's surroundings, where ocean might be allowed beside
 * none of them. A patch with only deleted neighbours waits for a later pass.
 */
final class DeletedBiomeReplacement {

    private static final int NONE = -1;

    private DeletedBiomeReplacement() {
    }

    static WorldLayout replace(HexGraph graph, WorldLayout world) {
        if (!usesAnyGraphBiome(graph, world)) {
            throw new IllegalArgumentException("the world (radius " + world.radius() + ") uses only biomes deleted from the graph: "
                + deletedIn(graph, world) + "; no neighbour is left to take a biome from");
        }
        HexLattice lattice = HexLattice.of(world.radius());
        WorldLayout current = world;
        while (current.biomeByCell().stream().anyMatch(biome -> !graph.contains(biome))) {
            current = onePass(graph, current, lattice);
        }
        return current;
    }

    /** On a connected map, a world with one kept hex always has a deleted patch touching a kept biome, so each pass makes progress. */
    private static boolean usesAnyGraphBiome(HexGraph graph, WorldLayout world) {
        return world.biomeByCell().stream().anyMatch(graph::contains);
    }

    /** Every deleted patch with a kept neighbour takes its biome, judged on the world as the pass starts. */
    private static WorldLayout onePass(HexGraph graph, WorldLayout world, HexLattice lattice) {
        LayoutRegions regions = LayoutRegions.of(world, lattice);
        int[][] edgesToKept = new int[regions.regionCount()][graph.biomes().size()];
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            countEdgesToKept(graph, world, lattice, regions, cell, edgesToKept);
        }
        List<BiomeId> biomes = new ArrayList<>(world.biomeByCell());
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            replaceCell(graph, biomes, cell, edgesToKept[regions.regionOf(cell)]);
        }
        return new WorldLayout(world.radius(), biomes);
    }

    private static void replaceCell(HexGraph graph, List<BiomeId> biomes, int cell, int[] patchEdgesToKept) {
        if (graph.contains(biomes.get(cell))) {
            return;
        }
        int replacement = mostShared(patchEdgesToKept);
        if (replacement != NONE) {
            biomes.set(cell, graph.biomes().get(replacement).id());
        }
    }

    private static void countEdgesToKept(HexGraph graph, WorldLayout world, HexLattice lattice, LayoutRegions regions, int cell, int[][] edgesToKept) {
        if (graph.contains(world.biomeByCell().get(cell))) {
            return;
        }
        for (int neighbour : lattice.neighbours(cell)) {
            graph.position(world.biomeByCell().get(neighbour)).ifPresent(kept -> edgesToKept[regions.regionOf(cell)][kept]++);
        }
    }

    /** Index of the kept biome with the most shared edges, the first on ties; NONE when no edge is shared. */
    private static int mostShared(int[] edges) {
        int best = NONE;
        for (int biome = 0; biome < edges.length; biome++) {
            if (edges[biome] > 0 && (best == NONE || edges[biome] > edges[best])) {
                best = biome;
            }
        }
        return best;
    }

    private static Set<BiomeId> deletedIn(HexGraph graph, WorldLayout world) {
        Set<BiomeId> deleted = new TreeSet<>(world.biomeByCell());
        deleted.removeIf(graph::contains);
        return deleted;
    }
}
