package biomegraph.builder;

import java.util.List;

/** Cost left at the end (0 when built), moves tried, and non-empty regions per biome in graph order. */
public record BuildStats(long finalCost, long movesMade, List<Integer> regionsPerBiome) {

    public BuildStats {
        regionsPerBiome = List.copyOf(regionsPerBiome);
        if (finalCost < 0 || movesMade < 0) {
            throw new IllegalArgumentException("cost and moves must be >= 0, got " + finalCost + " and " + movesMade);
        }
    }

    public int regionCount() {
        return regionsPerBiome.stream().mapToInt(Integer::intValue).sum();
    }
}
