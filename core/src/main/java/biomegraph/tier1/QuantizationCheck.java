package biomegraph.tier1;

import java.util.List;

import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;

/** A width range must contain at least one whole hex count. */
public final class QuantizationCheck implements GraphCheck {

    private static final String NAME = "quantization";

    @Override
    public List<Violation> check(HexGraph graph) {
        return graph.biomes().stream()
            .filter(biome -> graph.hexCount(biome.id()).isEmpty())
            .map(biome -> violation(biome, graph.hexCount(biome.id())))
            .toList();
    }

    private static Violation violation(BiomeNode biome, HexCountRange range) {
        return new Violation(NAME, biome.id() + " width " + biome.width().minBlocks() + ".." + biome.width().maxBlocks()
            + " blocks holds no whole hex count (" + range.min() + ".." + range.max() + ")");
    }
}
