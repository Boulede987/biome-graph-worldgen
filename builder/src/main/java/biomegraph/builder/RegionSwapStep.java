package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;

/**
 * Two regions of different biomes trade biomes, a set number of times. Regions are found again
 * before each swap, since a swap can join a region to a neighbour that now holds the same biome.
 */
final class RegionSwapStep implements VarietyStep {

    private final int swaps;

    RegionSwapStep(int swaps) {
        if (swaps < 1) {
            throw new IllegalArgumentException("a swap step needs at least 1 swap, got " + swaps);
        }
        this.swaps = swaps;
    }

    @Override
    public WorldLayout apply(WorldLayout world, SplittableRandom random) {
        if (world.biomeByCell().stream().distinct().count() < 2) {
            throw new IllegalArgumentException("a world of one biome has no two regions to swap");
        }
        HexLattice lattice = HexLattice.of(world.radius());
        List<BiomeId> biomes = new ArrayList<>(world.biomeByCell());
        for (int swap = 0; swap < swaps; swap++) {
            swapOnce(biomes, lattice, random);
        }
        return new WorldLayout(world.radius(), biomes);
    }

    /** A region and the biome it holds before the swap. */
    private record Side(int region, BiomeId biome) {
    }

    private static void swapOnce(List<BiomeId> biomes, HexLattice lattice, SplittableRandom random) {
        LayoutRegions regions = LayoutRegions.of(new WorldLayout(lattice.radius(), biomes), lattice);
        int firstCell = random.nextInt(biomes.size());
        int secondCell = cellOfOtherBiome(biomes, biomes.get(firstCell), random);
        exchange(biomes, regions, new Side(regions.regionOf(firstCell), biomes.get(firstCell)),
            new Side(regions.regionOf(secondCell), biomes.get(secondCell)));
    }

    /** Redrawn until another biome comes up: the world holds two biomes, and a list of candidates would cost a pass over every hex. */
    private static int cellOfOtherBiome(List<BiomeId> biomes, BiomeId biome, SplittableRandom random) {
        int cell;
        do {
            cell = random.nextInt(biomes.size());
        } while (biomes.get(cell).equals(biome));
        return cell;
    }

    private static void exchange(List<BiomeId> biomes, LayoutRegions regions, Side first, Side second) {
        for (int cell = 0; cell < biomes.size(); cell++) {
            if (regions.regionOf(cell) == first.region()) {
                biomes.set(cell, second.biome());
            } else if (regions.regionOf(cell) == second.region()) {
                biomes.set(cell, first.biome());
            }
        }
    }
}
