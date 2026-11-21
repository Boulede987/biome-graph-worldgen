package biomegraph.tier1;

import static biomegraph.tier1.TestGraphs.BEACH;
import static biomegraph.tier1.TestGraphs.OCEAN;
import static biomegraph.tier1.TestGraphs.PLAINS;
import static biomegraph.tier1.TestGraphs.VALID_RADIUS;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import biomegraph.graph.CompactShape;

class RadiusChecksTest {

    @Nested
    class Budget {
        @Test
        void passesWhenTheMinimumsFit() {
            assertPasses(new BudgetCheck(), TestGraphs.valid().hexGraph(), VALID_RADIUS);
        }

        @Test
        void failsWhenTheMinimumsExceedTheHexagon() {
            assertFails(new BudgetCheck(), TestGraphs.valid().hexGraph(), 3);
        }
    }

    @Nested
    class BorderLoop {
        @Test
        void passesWhenOneBorderRegionCanHoldTheRing() {
            assertPasses(new BorderLoopCheck(), TestGraphs.valid().hexGraph(), 16);
        }

        @Test
        void failsWhenTheRingOutgrowsTheOnlyBorderBiome() {
            assertFails(new BorderLoopCheck(), TestGraphs.valid().hexGraph(), 17);
        }

        @Test
        void passesWhenTwoBorderBiomesMayAlternate() {
            assertPasses(new BorderLoopCheck(), TestGraphs.valid().border(OCEAN, BEACH).hexGraph(), 17);
        }

        @Test
        void failsWhenTwoBorderBiomesMayNotTouch() {
            assertFails(new BorderLoopCheck(), TestGraphs.valid().border(OCEAN, PLAINS).hexGraph(), 17);
        }
    }

    @Nested
    class DepthReach {
        @Test
        void passesWhenTheDeepestBiomeFitsInside() {
            assertPasses(new DepthReachCheck(), TestGraphs.valid().hexGraph(), 2);
        }

        @Test
        void failsWhenTheDeepestBiomeLiesBeyondTheCentre() {
            assertFails(new DepthReachCheck(), TestGraphs.valid().hexGraph(), 1);
        }
    }

    @Nested
    class DepthRoom {
        @Test
        void passesWhenEachInnerHexagonHoldsItsBiomes() {
            assertPasses(new DepthRoomCheck(), smallOceanGraph(), 5);
        }

        @Test
        void failsWhenTheInnermostBiomesDoNotFit() {
            assertFails(new DepthRoomCheck(), smallOceanGraph(), 4);
        }

        private static HexGraph smallOceanGraph() {
            return TestGraphs.valid().biome(OCEAN, 100, 1000, new CompactShape(1.5)).hexGraph();
        }
    }

    private static void assertPasses(RadiusCheck check, HexGraph graph, int radius) {
        assertEquals(List.of(), check.check(graph, radius));
    }

    private static void assertFails(RadiusCheck check, HexGraph graph, int radius) {
        List<Violation> violations = check.check(graph, radius);
        assertEquals(1, violations.size(), violations::toString);
    }
}
