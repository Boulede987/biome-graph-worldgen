package biomegraph.tier1;

import java.util.List;

/** Every biome needs a chain of allowed pairs from the border, or it can never be placed. */
public final class ReachabilityCheck implements GraphCheck {

    private static final String NAME = "reachability";

    @Override
    public List<Violation> check(HexGraph graph) {
        return graph.biomes().stream()
            .filter(biome -> graph.depth(biome.id()).isEmpty())
            .map(biome -> new Violation(NAME, biome.id() + " has no chain of allowed pairs from the border"))
            .toList();
    }
}
