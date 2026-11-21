package biomegraph.tier1;

import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import biomegraph.hex.HexagonMap;

/**
 * Finds radii that pass every radius check. Passing is not monotonic in R (a border ring can
 * outgrow its biomes), so every candidate radius is checked, never inferred from a smaller one.
 */
public final class RadiusSearch {

    private static final int SMALLEST_RADIUS = 1;

    private final List<RadiusCheck> checks;
    private final int maxRadius;

    public RadiusSearch(List<RadiusCheck> checks, int maxRadius) {
        this.checks = List.copyOf(checks);
        this.maxRadius = maxRadius;
    }

    public static RadiusSearch standard(int maxRadius) {
        return new RadiusSearch(List.of(new BudgetCheck(), new BorderLoopCheck(), new DepthReachCheck(), new DepthRoomCheck()), maxRadius);
    }

    public int maxRadius() {
        return maxRadius;
    }

    public List<Violation> violationsAt(HexGraph graph, int radius) {
        return checks.stream().flatMap(check -> check.check(graph, radius).stream()).toList();
    }

    /** {@code R_lb}: below it no world exists. */
    public OptionalInt lowerBound(HexGraph graph) {
        return firstPassing(graph, SMALLEST_RADIUS, radius -> true);
    }

    /** Smallest passing radius from {@code from} whose minimum sizes fill at most {@code fillTarget} of the map. */
    public OptionalInt fillRadius(HexGraph graph, int from, double fillTarget) {
        int minimumTotal = graph.minimumHexTotal();
        return firstPassing(graph, from, radius -> minimumTotal <= fillTarget * HexagonMap.cellCount(radius));
    }

    private OptionalInt firstPassing(HexGraph graph, int from, IntPredicate extraCondition) {
        return IntStream.rangeClosed(from, maxRadius)
            .filter(extraCondition)
            .filter(radius -> violationsAt(graph, radius).isEmpty())
            .findFirst();
    }
}
