package biomegraph.graph;

import java.util.OptionalInt;

/** Two biomes that may touch; stored unordered ({@code first < second}), so adjacency is symmetric by construction. */
public record AllowedPair(BiomeId first, BiomeId second, OptionalInt blendWidthBlocks) implements Comparable<AllowedPair> {

    public AllowedPair {
        if (first.compareTo(second) > 0) {
            BiomeId swapped = first;
            first = second;
            second = swapped;
        }
    }

    @Override
    public int compareTo(AllowedPair other) {
        int firstOrder = first.compareTo(other.first);
        return firstOrder != 0 ? firstOrder : second.compareTo(other.second);
    }
}
