package biomegraph.builder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

import biomegraph.hex.HexCountRange;
import biomegraph.tier1.HexGraph;

/**
 * The regions a build aims for: region r holds biome biomeByRegion[r] (graph index) and aims for
 * targetByRegion[r] hexes. Regions 0..biomes-1 are one per biome in graph order; copies of biomes
 * drawn uniformly among those whose minimum still fits follow until the region minima reach
 * copyFill * cells. Every region then sits the same
 * fraction of the way from its minimum to its maximum, the fraction chosen so the targets add up to
 * the cells, capped at the maxima and floored at the minima.
 */
public record RegionPlan(List<Integer> biomeByRegion, List<Integer> targetByRegion) {

    /** Leaves most of the map for growth past the minima; hole filling adds the copies the gaps still need. */
    public static final double DEFAULT_COPY_FILL = 0.4;

    public RegionPlan {
        biomeByRegion = List.copyOf(biomeByRegion);
        targetByRegion = List.copyOf(targetByRegion);
        if (biomeByRegion.size() != targetByRegion.size()) {
            throw new IllegalArgumentException(biomeByRegion.size() + " region biomes but " + targetByRegion.size() + " targets");
        }
    }

    public static RegionPlan draw(HexGraph graph, int cells, double copyFill, SplittableRandom random) {
        requireCopyFill(copyFill);
        List<Integer> biomeByRegion = new ArrayList<>(IntStream.range(0, graph.biomes().size()).boxed().toList());
        long minima = minimaOf(graph, biomeByRegion);
        if (minima > cells) {
            throw new IllegalArgumentException("one region per biome needs " + minima + " hexes, the map has " + cells);
        }
        addCopies(graph, biomeByRegion, minima, cells, copyFill * cells, random);
        return new RegionPlan(biomeByRegion, spreadCells(graph, biomeByRegion, cells));
    }

    public static void requireCopyFill(double copyFill) {
        if (!(copyFill >= 0 && copyFill < 1)) {
            throw new IllegalArgumentException("copy fill must be in [0, 1), got " + copyFill);
        }
    }

    public int regionCount() {
        return biomeByRegion.size();
    }

    /** Region count of each biome, in graph order. */
    public List<Integer> regionsPerBiome(int biomeCount) {
        int[] regions = new int[biomeCount];
        biomeByRegion.forEach(biome -> regions[biome]++);
        return IntStream.of(regions).boxed().toList();
    }

    private static long minimaOf(HexGraph graph, List<Integer> biomeByRegion) {
        long minima = 0;
        for (int biome : biomeByRegion) {
            minima += minimum(graph, biome);
        }
        return minima;
    }

    /** Stops at the goal, or earlier when no biome's minimum fits in the cells left. */
    private static void addCopies(HexGraph graph, List<Integer> biomeByRegion, long minima, int cells, double minimaGoal,
                                  SplittableRandom random) {
        long total = minima;
        while (total < minimaGoal) {
            List<Integer> fitting = fittingBiomes(graph, cells - total);
            if (fitting.isEmpty()) {
                return;
            }
            int biome = fitting.get(random.nextInt(fitting.size()));
            biomeByRegion.add(biome);
            total += minimum(graph, biome);
        }
    }

    private static List<Integer> fittingBiomes(HexGraph graph, long room) {
        return IntStream.range(0, graph.biomes().size()).filter(biome -> minimum(graph, biome) <= room).boxed().toList();
    }

    private static List<Integer> spreadCells(HexGraph graph, List<Integer> biomeByRegion, int cells) {
        int regions = biomeByRegion.size();
        int[] minimum = new int[regions];
        int[] maximum = new int[regions];
        for (int region = 0; region < regions; region++) {
            minimum[region] = minimum(graph, biomeByRegion.get(region));
            maximum[region] = range(graph, biomeByRegion.get(region)).max();
        }
        double fraction = fillFraction(minimum, maximum, cells);
        double[] exact = new double[regions];
        int[] targets = new int[regions];
        for (int region = 0; region < regions; region++) {
            exact[region] = minimum[region] + fraction * (maximum[region] - minimum[region]);
            targets[region] = (int) Math.floor(exact[region]);
        }
        spreadRemainder(targets, exact, maximum, cells);
        return IntStream.of(targets).boxed().toList();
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
    private static void spreadRemainder(int[] targets, double[] exact, int[] maximum, int cells) {
        int remainder = cells - IntStream.of(targets).sum();
        List<Integer> byFraction = IntStream.range(0, targets.length).boxed()
            .filter(region -> targets[region] < maximum[region])
            .sorted(Comparator.comparingDouble((Integer region) -> targets[region] - exact[region]).thenComparingInt(region -> region))
            .toList();
        for (int index = 0; index < byFraction.size() && remainder > 0; index++, remainder--) {
            targets[byFraction.get(index)]++;
        }
    }

    /** A region holds at least one hex even when the biome's minimum width rounds to none. */
    private static int minimum(HexGraph graph, int biome) {
        return Math.max(1, range(graph, biome).min());
    }

    private static HexCountRange range(HexGraph graph, int biome) {
        return graph.hexCount(graph.biomes().get(biome).id());
    }
}
