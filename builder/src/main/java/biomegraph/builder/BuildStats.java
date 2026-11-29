package biomegraph.builder;

/** How far each stage got: seed conflicts left, cost after growth, cost at the end. */
public record BuildStats(int placementConflicts, long costAfterGrowth, long finalCost) {
}
