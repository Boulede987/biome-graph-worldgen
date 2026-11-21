package biomegraph.tier1;

import java.util.List;

import biomegraph.hex.HexagonMap;

/** Every biome appears at least once, so the minimum sizes must fit the hexagon. */
public final class BudgetCheck implements RadiusCheck {

    private static final String NAME = "budget";

    @Override
    public List<Violation> check(HexGraph graph, int radius) {
        int needed = graph.minimumHexTotal();
        int available = HexagonMap.cellCount(radius);
        if (needed > available) {
            return List.of(new Violation(NAME, "minimum sizes need " + needed + " hexes, radius " + radius + " has " + available));
        }
        return List.of();
    }
}
