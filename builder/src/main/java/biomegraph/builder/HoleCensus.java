package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/**
 * The holes of a partition: each connected patch of unclaimed cells, with the biomes around it and
 * the verdict on what could fill it. A biome is legal in a hole when it may touch every biome around,
 * is deep enough for every cell, and is border-legal if the hole reaches the rim.
 */
public final class HoleCensus {

    private HoleCensus() {
    }

    public static List<Hole> of(Partition partition) {
        return UnclaimedPatches.of(partition).stream().map(cells -> classify(partition, cells)).toList();
    }

    private static Hole classify(Partition partition, List<Integer> cells) {
        HexLattice lattice = partition.lattice();
        TreeSet<Integer> regions = new TreeSet<>();
        boolean onRim = false;
        for (int cell : cells) {
            onRim |= lattice.outsideEdgeCount(cell) > 0;
            for (int neighbour : lattice.neighbours(cell)) {
                if (partition.regionAt(neighbour) != Partition.UNCLAIMED) {
                    regions.add(partition.regionAt(neighbour));
                }
            }
        }
        TreeSet<Integer> around = new TreeSet<>();
        regions.forEach(region -> around.add(partition.biomeOf(region)));
        List<BiomeId> candidates = new ArrayList<>();
        boolean fillable = false;
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            if (legalIn(partition, biome, around, cells, onRim)) {
                candidates.add(partition.biome(biome));
                fillable |= fits(partition, biome, regions, cells.size());
            }
        }
        HoleVerdict verdict = candidates.isEmpty() ? HoleVerdict.NO_FILLER : fillable ? HoleVerdict.FILLABLE : HoleVerdict.TOO_SMALL;
        return new Hole(cells.size(), onRim, around.stream().map(partition::biome).toList(), verdict, candidates);
    }

    private static boolean legalIn(Partition partition, int biome, TreeSet<Integer> around, List<Integer> cells, boolean onRim) {
        for (int other : around) {
            if (!partition.legal(biome, other)) {
                return false;
            }
        }
        return (!onRim || partition.borderLegal(biome)) && cells.stream().allMatch(cell -> partition.deepEnough(cell, biome));
    }

    /**
     * The single neighbouring region of the biome has room for the hole, or no region of the biome
     * borders it and the biome's minimum fits; two bordering regions would merge.
     */
    private static boolean fits(Partition partition, int biome, TreeSet<Integer> regions, int holeSize) {
        List<Integer> ofBiome = regions.stream().filter(region -> partition.biomeOf(region) == biome).toList();
        if (ofBiome.isEmpty()) {
            return partition.graph().hexCount(partition.biome(biome)).min() <= holeSize;
        }
        int region = ofBiome.get(0);
        return ofBiome.size() == 1 && partition.size(region) + holeSize <= partition.hexCount(region).max();
    }
}
