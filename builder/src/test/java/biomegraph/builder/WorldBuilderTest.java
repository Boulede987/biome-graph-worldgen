package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.tier1.HexGraph;

class WorldBuilderTest {

    private static final int RADIUS = 5;
    static final BuildBudget SMALL_MAP_BUDGET = new BuildBudget(10_000, 200_000);
    private static final BuildBudget NO_REPAIR = new BuildBudget(0, 0);

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void aSolvableGraphGivesAWorldTheValidatorAccepts(long seed) {
        HexGraph graph = HexGraph.of(SeedPlacementTest.CHAIN);

        BuildResult result = new WorldBuilder().build(graph, HexLattice.of(RADIUS), seed, SMALL_MAP_BUDGET);

        Built built = assertInstanceOf(Built.class, result, result::toString);
        assertEquals(List.of(), LayoutValidator.violations(graph, built.layout()));
    }

    @Test
    void noStepsLeavesTheWorldUnfinished() {
        BuildResult result = new WorldBuilder().build(HexGraph.of(SeedPlacementTest.CHAIN), HexLattice.of(RADIUS), 1, NO_REPAIR);

        assertInstanceOf(Failed.class, result);
    }
}
