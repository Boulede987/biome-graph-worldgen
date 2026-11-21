package biomegraph.tier1;

import java.util.List;

/** Some biome must be allowed on the border, since every border hex touches it. */
public final class BorderCheck implements GraphCheck {

    private static final String NAME = "border";

    @Override
    public List<Violation> check(HexGraph graph) {
        if (graph.graph().borderNeighbours().isEmpty()) {
            return List.of(new Violation(NAME, "no biome may touch the border, so no border hex can be filled"));
        }
        return List.of();
    }
}
