package biomegraph.tier1;

import java.util.List;

/** A biome of depth d needs a hex d steps inside; the centre of radius R is R + 1 steps in. */
public final class DepthReachCheck implements RadiusCheck {

    private static final String NAME = "depth-reach";

    @Override
    public List<Violation> check(HexGraph graph, int radius) {
        int deepestPlace = radius + 1;
        return graph.biomes().stream()
            .filter(biome -> graph.depth(biome.id()).orElse(0) > deepestPlace)
            .map(biome -> new Violation(NAME, biome.id() + " has depth " + graph.depth(biome.id()).getAsInt()
                + " but radius " + radius + " reaches only " + deepestPlace + " steps inside"))
            .toList();
    }
}
