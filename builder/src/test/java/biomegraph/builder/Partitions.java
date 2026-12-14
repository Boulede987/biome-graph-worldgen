package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Test helper: empty partitions over a region plan, with region r = biome r for one region per biome. */
final class Partitions {

    private Partitions() {
    }

    static Partition onePerBiome(HexGraph graph, HexLattice lattice) {
        return new Partition(graph, lattice, RegionPlan.draw(graph, lattice.cellCount(), 0, new SplittableRandom(0)));
    }

    /** Index of the biome in graph order, which is sorted by id, not the order the test graph lists them. */
    static int biomeIndex(HexGraph graph, BiomeId id) {
        List<BiomeId> ids = graph.biomes().stream().map(BiomeNode::id).toList();
        int index = ids.indexOf(id);
        if (index < 0) {
            throw new IllegalArgumentException("no biome " + id + " in " + ids);
        }
        return index;
    }

    static Partition withCopies(HexGraph graph, HexLattice lattice, double copyFill, SplittableRandom random) {
        return new Partition(graph, lattice, RegionPlan.draw(graph, lattice.cellCount(), copyFill, random));
    }
}
