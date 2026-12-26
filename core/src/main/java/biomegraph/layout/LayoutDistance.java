package biomegraph.layout;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.hex.HexSymmetry;

/**
 * How alike two worlds are: the share of biome pairs that touch in either world and touch in both,
 * and the share of hexes holding the same biome, at the best of the 12 orientations. Lower means
 * more different.
 */
public record LayoutDistance(double sharedPairsPercent, double samePlacePercent) {

    private static final double PERCENT = 100.0;

    private record TouchingPair(BiomeId lower, BiomeId higher) {

        static TouchingPair of(BiomeId one, BiomeId other) {
            return one.compareTo(other) < 0 ? new TouchingPair(one, other) : new TouchingPair(other, one);
        }
    }

    /** A world's lattice, its 12 orientation maps and its touching pairs, computed once per world. */
    private record Measured(WorldLayout world, HexLattice lattice, List<int[]> landingByOrientation, Set<TouchingPair> pairs) {

        static Measured of(WorldLayout world) {
            HexLattice lattice = HexLattice.of(world.radius());
            List<int[]> landings = new ArrayList<>();
            for (int orientation = 0; orientation < HexSymmetry.ORIENTATIONS; orientation++) {
                landings.add(HexSymmetry.wholeMap(lattice, orientation));
            }
            return new Measured(world, lattice, landings, touchingPairs(world, lattice));
        }
    }

    public static LayoutDistance between(WorldLayout first, WorldLayout second) {
        return against(Measured.of(first), second);
    }

    /** The highest of each share over the library; each may come from a different library world. */
    public static LayoutDistance closest(WorldLayout world, List<WorldLayout> library) {
        if (library.isEmpty()) {
            throw new IllegalArgumentException("an empty library has no closest world");
        }
        Measured measured = Measured.of(world);
        double pairs = 0;
        double place = 0;
        for (WorldLayout libraryWorld : library) {
            LayoutDistance distance = against(measured, libraryWorld);
            pairs = Math.max(pairs, distance.sharedPairsPercent());
            place = Math.max(place, distance.samePlacePercent());
        }
        return new LayoutDistance(pairs, place);
    }

    private static LayoutDistance against(Measured first, WorldLayout second) {
        if (first.world().radius() != second.radius()) {
            throw new IllegalArgumentException("worlds of radius " + first.world().radius() + " and " + second.radius() + " cannot be compared");
        }
        Set<TouchingPair> secondPairs = touchingPairs(second, first.lattice());
        return new LayoutDistance(sharedPairs(first.pairs(), secondPairs), bestSamePlace(first, second));
    }

    /** Two worlds with no touching pair at all have the same (empty) pair set, so they count as fully alike. */
    private static double sharedPairs(Set<TouchingPair> firstPairs, Set<TouchingPair> secondPairs) {
        Set<TouchingPair> either = new HashSet<>(firstPairs);
        either.addAll(secondPairs);
        Set<TouchingPair> both = new HashSet<>(firstPairs);
        both.retainAll(secondPairs);
        return either.isEmpty() ? PERCENT : PERCENT * both.size() / either.size();
    }

    private static Set<TouchingPair> touchingPairs(WorldLayout layout, HexLattice lattice) {
        Set<TouchingPair> pairs = new HashSet<>();
        List<BiomeId> biomes = layout.biomeByCell();
        for (int cell = 0; cell < biomes.size(); cell++) {
            addPairsAround(biomes, lattice, cell, pairs);
        }
        return pairs;
    }

    private static void addPairsAround(List<BiomeId> biomes, HexLattice lattice, int cell, Set<TouchingPair> pairs) {
        BiomeId biome = biomes.get(cell);
        for (int neighbour : lattice.neighbours(cell)) {
            if (!biome.equals(biomes.get(neighbour))) {
                pairs.add(TouchingPair.of(biome, biomes.get(neighbour)));
            }
        }
    }

    private static double bestSamePlace(Measured first, WorldLayout second) {
        double best = 0;
        for (int[] landing : first.landingByOrientation()) {
            best = Math.max(best, samePlace(first.world().biomeByCell(), second.biomeByCell(), landing));
        }
        return best;
    }

    /** {@code landingOfCell[cell]} is where a cell of the second world lands on the first. */
    private static double samePlace(List<BiomeId> firstBiomes, List<BiomeId> secondBiomes, int[] landingOfCell) {
        int same = 0;
        for (int cell = 0; cell < landingOfCell.length; cell++) {
            same += firstBiomes.get(landingOfCell[cell]).equals(secondBiomes.get(cell)) ? 1 : 0;
        }
        return PERCENT * same / landingOfCell.length;
    }
}
