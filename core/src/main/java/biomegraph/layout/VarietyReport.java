package biomegraph.layout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;

/**
 * How varied generated worlds are. The library worlds measured against each other give the graph's
 * own range. Generated worlds count as varied when, on both shares (shared pairs and same place),
 * their median distance to the closest library world is no more alike than the most alike pair of library
 * worlds. The distances between generated worlds are reported only.
 */
public record VarietyReport(List<LayoutDistance> library, List<LayoutDistance> toClosestLibrary, List<LayoutDistance> betweenGenerated) {

    public static final int SMALLEST_LIBRARY = 2;

    public VarietyReport {
        library = List.copyOf(library);
        toClosestLibrary = List.copyOf(toClosestLibrary);
        betweenGenerated = List.copyOf(betweenGenerated);
        if (library.isEmpty()) {
            throw new IllegalArgumentException("the library's own range needs at least one pair of library worlds");
        }
    }

    public static VarietyReport of(List<WorldLayout> library, List<WorldLayout> generated) {
        if (library.size() < SMALLEST_LIBRARY) {
            throw new IllegalArgumentException("the library's own range needs at least " + SMALLEST_LIBRARY + " library worlds, got " + library.size());
        }
        List<LayoutDistance> toClosest = generated.stream().map(world -> LayoutDistance.closest(world, library)).toList();
        return new VarietyReport(pairwise(library), toClosest, pairwise(generated));
    }

    public boolean medianWithinLibraryRange() {
        if (toClosestLibrary.isEmpty()) {
            throw new IllegalStateException("no generated world to judge");
        }
        return median(toClosestLibrary, LayoutDistance::sharedPairsPercent) <= highest(library, LayoutDistance::sharedPairsPercent)
            && median(toClosestLibrary, LayoutDistance::samePlacePercent) <= highest(library, LayoutDistance::samePlacePercent);
    }

    public static double median(List<LayoutDistance> distances, ToDoubleFunction<LayoutDistance> share) {
        double[] sorted = shares(distances, share).sorted().toArray();
        int middle = sorted.length / 2;
        return sorted.length % 2 == 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2;
    }

    public static double highest(List<LayoutDistance> distances, ToDoubleFunction<LayoutDistance> share) {
        return shares(distances, share).max().orElseThrow();
    }

    private static DoubleStream shares(List<LayoutDistance> distances, ToDoubleFunction<LayoutDistance> share) {
        if (distances.isEmpty()) {
            throw new IllegalArgumentException("no distance to summarise");
        }
        double[] values = distances.stream().mapToDouble(share).toArray();
        for (double value : values) {
            if (Double.isNaN(value)) {
                throw new IllegalArgumentException("a share is not a number: " + distances);
            }
        }
        return Arrays.stream(values);
    }

    private static List<LayoutDistance> pairwise(List<WorldLayout> worlds) {
        List<LayoutDistance> distances = new ArrayList<>();
        for (int first = 0; first < worlds.size(); first++) {
            for (int second = first + 1; second < worlds.size(); second++) {
                distances.add(LayoutDistance.between(worlds.get(first), worlds.get(second)));
            }
        }
        return distances;
    }
}
