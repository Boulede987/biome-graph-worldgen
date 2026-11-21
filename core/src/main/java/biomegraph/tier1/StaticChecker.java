package biomegraph.tier1;

import java.util.List;
import java.util.OptionalInt;

import biomegraph.graph.BiomeGraph;

/** Runs every Tier 1 check and the radius search on one graph. */
public final class StaticChecker {

    // Search cap only, not R_max: R_max comes from Tier 3 measurements.
    public static final int DEFAULT_MAX_RADIUS = 200;
    public static final double DEFAULT_FILL_TARGET = 0.6;

    private static final List<GraphCheck> GRAPH_CHECKS = List.of(
        new QuantizationCheck(), new WidthCheck(), new RequiredAllowedCheck(), new ReachabilityCheck(),
        new BorderCheck(), new PlanarityCheck(), new BoundaryCapacityCheck(), new ElongationCheck()
    );

    private final RadiusSearch radiusSearch;
    private final double fillTarget;

    public StaticChecker(int maxRadius, double fillTarget) {
        this.radiusSearch = RadiusSearch.standard(maxRadius);
        this.fillTarget = fillTarget;
    }

    public static StaticChecker standard() {
        return new StaticChecker(DEFAULT_MAX_RADIUS, DEFAULT_FILL_TARGET);
    }

    public Tier1Report run(BiomeGraph graph) {
        HexGraph hexGraph = HexGraph.of(graph);
        List<Violation> graphViolations = GRAPH_CHECKS.stream().flatMap(check -> check.check(hexGraph).stream()).toList();
        OptionalInt lowerBound = radiusSearch.lowerBound(hexGraph);
        if (lowerBound.isEmpty()) {
            List<Violation> atCap = radiusSearch.violationsAt(hexGraph, radiusSearch.maxRadius());
            return new Tier1Report(graphViolations, lowerBound, atCap, OptionalInt.empty());
        }
        OptionalInt fillRadius = radiusSearch.fillRadius(hexGraph, lowerBound.getAsInt(), fillTarget);
        return new Tier1Report(graphViolations, lowerBound, List.of(), fillRadius);
    }
}
