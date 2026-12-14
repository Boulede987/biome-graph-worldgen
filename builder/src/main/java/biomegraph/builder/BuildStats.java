package biomegraph.builder;

import java.util.List;

/**
 * How far each stage got: seed conflicts left, regions hole filling added, cost after growth and
 * hole filling, cost at the end, and regions per biome in graph order (added ones included).
 */
public record BuildStats(int placementConflicts, int addedRegions, long costAfterGrowth, long finalCost, List<Integer> regionsPerBiome) {

    public BuildStats {
        regionsPerBiome = List.copyOf(regionsPerBiome);
    }

    public int regionCount() {
        return regionsPerBiome.stream().mapToInt(Integer::intValue).sum();
    }
}
