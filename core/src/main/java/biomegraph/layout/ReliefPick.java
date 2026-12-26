package biomegraph.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.hex.HexLattice;

/**
 * Each hex's relief: one per region, at random among its biome's reliefs. A region draws from the
 * seed and its first hex alone, so one region's choices never shift another's.
 */
public final class ReliefPick {

    private static final long SEED_SALT = 0x52454C4945465331L;
    /** Spreads neighbouring first hexes over the seed space. */
    private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private ReliefPick() {
    }

    public static List<ReliefId> of(BiomeGraph graph, WorldLayout layout, long seed) {
        LayoutRegions regions = LayoutRegions.of(layout, HexLattice.of(layout.radius()));
        ReliefId[] reliefOfRegion = new ReliefId[regions.regionCount()];
        List<ReliefId> reliefByCell = new ArrayList<>(layout.biomeByCell().size());
        for (int cell = 0; cell < layout.biomeByCell().size(); cell++) {
            reliefByCell.add(reliefOfCell(graph, layout, seed, regions, reliefOfRegion, cell));
        }
        return List.copyOf(reliefByCell);
    }

    /** The first hex reached of each region draws for it, as regions are numbered in hex order. */
    private static ReliefId reliefOfCell(BiomeGraph graph, WorldLayout layout, long seed, LayoutRegions regions, ReliefId[] reliefOfRegion, int cell) {
        int region = regions.regionOf(cell);
        if (reliefOfRegion[region] == null) {
            reliefOfRegion[region] = drawn(graph, layout.biomeByCell().get(cell), seed, cell);
        }
        return reliefOfRegion[region];
    }

    private static ReliefId drawn(BiomeGraph graph, BiomeId biome, long seed, int firstCell) {
        List<ReliefId> reliefs = graph.reliefsOf(biome);
        if (reliefs.isEmpty()) {
            throw new IllegalStateException(biome + " has no relief; give it at least one \"reliefs\" entry in the graph");
        }
        return reliefs.get(new SplittableRandom(seed ^ SEED_SALT ^ (firstCell * GOLDEN_GAMMA)).nextInt(reliefs.size()));
    }
}
