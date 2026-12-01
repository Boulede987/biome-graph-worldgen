package biomegraph.builder;

import java.util.List;

/** How far each stage got: seed conflicts left, cost after growth, cost at the end, and regions per biome in graph order. */
public record BuildStats(int placementConflicts, long costAfterGrowth, long finalCost, List<Integer> regionsPerBiome) {

    public BuildStats {
        regionsPerBiome = List.copyOf(regionsPerBiome);
    }

    public int regionCount() {
        return regionsPerBiome.stream().mapToInt(Integer::intValue).sum();
    }
}
