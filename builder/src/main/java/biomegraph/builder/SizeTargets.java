package biomegraph.builder;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;
import biomegraph.tier1.HexGraph;

/**
 * Target hex count per biome, in graph order: every biome sits the same fraction of the way from its
 * minimum to its maximum, the fraction chosen so the targets add up to the map's cells. Targets
 * cap at the maxima when the map is larger and floor at the minima when it is smaller.
 */
public final class SizeTargets {

    private SizeTargets() {
    }

    public static int[] of(HexGraph graph, int cells) {
        List<BiomeNode> biomes = graph.biomes();
        int[] minimum = new int[biomes.size()];
        int[] maximum = new int[biomes.size()];
        for (int biome = 0; biome < biomes.size(); biome++) {
            HexCountRange range = graph.hexCount(biomes.get(biome).id());
            minimum[biome] = Math.max(1, range.min());
            maximum[biome] = range.max();
        }
        double fraction = fillFraction(minimum, maximum, cells);
        double[] exact = new double[biomes.size()];
        int[] targets = new int[biomes.size()];
        for (int biome = 0; biome < biomes.size(); biome++) {
            exact[biome] = minimum[biome] + fraction * (maximum[biome] - minimum[biome]);
            targets[biome] = (int) Math.floor(exact[biome]);
        }
        distributeRemainder(targets, exact, maximum, cells);
        return targets;
    }

    private static double fillFraction(int[] minimum, int[] maximum, int cells) {
        long minimumTotal = IntStream.of(minimum).asLongStream().sum();
        long spread = IntStream.of(maximum).asLongStream().sum() - minimumTotal;
        if (spread == 0) {
            return 0;
        }
        return Math.clamp((double) (cells - minimumTotal) / spread, 0.0, 1.0);
    }

    /** Rounding down leaves a few cells over; they go to the largest fractional parts first. */
    private static void distributeRemainder(int[] targets, double[] exact, int[] maximum, int cells) {
        int remainder = cells - IntStream.of(targets).sum();
        List<Integer> byFraction = IntStream.range(0, targets.length).boxed()
            .filter(biome -> targets[biome] < maximum[biome])
            .sorted(Comparator.comparingDouble((Integer biome) -> targets[biome] - exact[biome]).thenComparingInt(biome -> biome))
            .toList();
        for (int index = 0; index < byFraction.size() && remainder > 0; index++, remainder--) {
            targets[byFraction.get(index)]++;
        }
    }
}
