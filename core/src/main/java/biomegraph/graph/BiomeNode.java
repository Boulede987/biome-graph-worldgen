package biomegraph.graph;

import java.util.List;
import java.util.OptionalInt;

public record BiomeNode(BiomeId id, WidthRange width, OptionalInt maxWidthBlocks, ShapeProfile shape, List<Requirement> requirements) {

    public BiomeNode {
        requirements = List.copyOf(requirements);
        if (maxWidthBlocks.isPresent() && maxWidthBlocks.getAsInt() <= 0) {
            throw new IllegalArgumentException(id + ": maxWidthBlocks must be positive, got " + maxWidthBlocks.getAsInt());
        }
    }
}
