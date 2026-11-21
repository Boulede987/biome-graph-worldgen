package biomegraph.tier1;

import java.util.List;

import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexUnits;

/** A max width must allow at least one hex across. */
public final class WidthCheck implements GraphCheck {

    private static final String NAME = "width";
    private static final int MINIMUM_HEXES_ACROSS = 1;

    @Override
    public List<Violation> check(HexGraph graph) {
        return graph.biomes().stream()
            .filter(WidthCheck::tooNarrow)
            .map(biome -> new Violation(NAME, biome.id() + " max width " + biome.maxWidthBlocks().getAsInt() + " blocks is under one hex across"))
            .toList();
    }

    private static boolean tooNarrow(BiomeNode biome) {
        return biome.maxWidthBlocks().isPresent() && HexUnits.maxWidthHexes(biome.maxWidthBlocks().getAsInt()) < MINIMUM_HEXES_ACROSS;
    }
}
