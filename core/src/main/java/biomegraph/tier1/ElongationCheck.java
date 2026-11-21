package biomegraph.tier1;

import java.util.List;
import java.util.stream.IntStream;

import biomegraph.graph.BiomeNode;
import biomegraph.graph.ElongatedShape;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.Perimeter;

/** An elongated biome needs some region size whose longest outline reaches its minimum perimeter ratio. */
public final class ElongationCheck implements GraphCheck {

    private static final String NAME = "elongation";
    private static final int SMALLEST_REGION = 1;

    @Override
    public List<Violation> check(HexGraph graph) {
        return graph.biomes().stream()
            .filter(biome -> biome.shape() instanceof ElongatedShape)
            .filter(biome -> !canElongate(biome, graph.hexCount(biome.id())))
            .map(biome -> violation(biome, graph.hexCount(biome.id())))
            .toList();
    }

    private static boolean canElongate(BiomeNode biome, HexCountRange range) {
        double ratio = ((ElongatedShape) biome.shape()).minPerimeterRatio();
        return IntStream.rangeClosed(Math.max(range.min(), SMALLEST_REGION), range.max())
            .anyMatch(cells -> Perimeter.straightLine(cells) >= ratio * Perimeter.minimum(cells));
    }

    private static Violation violation(BiomeNode biome, HexCountRange range) {
        return new Violation(NAME, biome.id() + " regions of " + range.min() + ".." + range.max()
            + " hexes cannot reach perimeter ratio " + ((ElongatedShape) biome.shape()).minPerimeterRatio());
    }
}
