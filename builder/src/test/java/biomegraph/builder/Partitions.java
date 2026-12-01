package biomegraph.builder;

import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Test helper: empty partitions over a region plan, with region r = biome r for one region per biome. */
final class Partitions {

    private Partitions() {
    }

    static Partition onePerBiome(HexGraph graph, HexLattice lattice) {
        return new Partition(graph, lattice, RegionPlan.draw(graph, lattice.cellCount(), 0, new SplittableRandom(0)));
    }

    static Partition withCopies(HexGraph graph, HexLattice lattice, double copyFill, SplittableRandom random) {
        return new Partition(graph, lattice, RegionPlan.draw(graph, lattice.cellCount(), copyFill, random));
    }
}
