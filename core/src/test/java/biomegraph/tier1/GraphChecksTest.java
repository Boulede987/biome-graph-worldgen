package biomegraph.tier1;

import static biomegraph.tier1.TestGraphs.BEACH;
import static biomegraph.tier1.TestGraphs.OCEAN;
import static biomegraph.tier1.TestGraphs.PLAINS;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;

class GraphChecksTest {

    @Nested
    class Quantization {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new QuantizationCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenNoWholeHexCountFitsTheRange() {
            assertFailsNaming(new QuantizationCheck(), TestGraphs.valid().biome(PLAINS, 110, 140, new CompactShape(1.5)).hexGraph(), PLAINS);
        }
    }

    @Nested
    class Width {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new WidthCheck(), TestGraphs.valid().maxWidth(PLAINS, 200).hexGraph());
        }

        @Test
        void failsWhenTheMaxWidthIsUnderOneHex() {
            assertFailsNaming(new WidthCheck(), TestGraphs.valid().maxWidth(PLAINS, 50).hexGraph(), PLAINS);
        }
    }

    @Nested
    class RequiredAllowed {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new RequiredAllowedCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenNoAlternativeIsAnAllowedNeighbour() {
            assertFailsNaming(new RequiredAllowedCheck(), TestGraphs.valid().withoutPair(OCEAN, BEACH).hexGraph(), BEACH);
        }
    }

    @Nested
    class Reachability {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new ReachabilityCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenABiomeHasNoPathFromTheBorder() {
            assertFailsNaming(new ReachabilityCheck(), TestGraphs.valid().withoutPair(BEACH, PLAINS).hexGraph(), PLAINS);
        }
    }

    @Nested
    class Border {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new BorderCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenNothingMayTouchTheBorder() {
            List<Violation> violations = new BorderCheck().check(TestGraphs.valid().border().hexGraph());

            assertEquals(1, violations.size());
        }
    }

    @Nested
    class Planarity {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new PlanarityCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenFiveBiomesMustAllTouchEachOther() {
            TestGraphs graph = TestGraphs.valid();
            List<BiomeId> clique = ids("k", 5);
            for (int index = 0; index < clique.size(); index++) {
                List<Requirement> laterOnes = clique.subList(index + 1, clique.size()).stream().map(other -> new Requirement(List.of(other))).toList();
                graph.biome(clique.get(index), 500, 800, new CompactShape(1.5), laterOnes.toArray(Requirement[]::new));
            }

            assertEquals(1, new PlanarityCheck().check(graph.hexGraph()).size());
        }
    }

    @Nested
    class BoundaryCapacity {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new BoundaryCapacityCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenAOneHexRegionMustTouchSevenBiomes() {
            TestGraphs graph = TestGraphs.valid();
            List<BiomeId> neighbours = ids("n", 7);
            neighbours.forEach(neighbour -> graph.biome(neighbour, 500, 800, new CompactShape(1.5)));
            BiomeId crowded = BiomeId.parse("test:crowded");
            graph.biome(crowded, 100, 100, new CompactShape(1.0),
                neighbours.stream().map(neighbour -> new Requirement(List.of(neighbour))).toArray(Requirement[]::new));

            assertFailsNaming(new BoundaryCapacityCheck(), graph.hexGraph(), crowded);
        }

        @Test
        void countsAlternativesSharingABiomeOnce() {
            TestGraphs graph = TestGraphs.valid();
            BiomeId tiny = BiomeId.parse("test:tiny");
            graph.biome(tiny, 100, 100, new CompactShape(1.0),
                new Requirement(List.of(OCEAN, BEACH)), new Requirement(List.of(OCEAN, PLAINS)));

            assertPasses(new BoundaryCapacityCheck(), graph.hexGraph());
        }
    }

    @Nested
    class Elongation {
        @Test
        void passesOnAValidGraph() {
            assertPasses(new ElongationCheck(), TestGraphs.valid().hexGraph());
        }

        @Test
        void failsWhenTheRegionIsTooSmallToBeLong() {
            assertFailsNaming(new ElongationCheck(), TestGraphs.valid().biome(BEACH, 100, 150, new ElongatedShape(1.5), new Requirement(List.of(OCEAN))).hexGraph(), BEACH);
        }
    }

    static List<BiomeId> ids(String prefix, int count) {
        List<BiomeId> ids = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            ids.add(BiomeId.parse("test:" + prefix + index));
        }
        return ids;
    }

    private static void assertPasses(GraphCheck check, HexGraph graph) {
        assertEquals(List.of(), check.check(graph));
    }

    private static void assertFailsNaming(GraphCheck check, HexGraph graph, BiomeId biome) {
        List<Violation> violations = check.check(graph);
        assertAll(
            () -> assertEquals(1, violations.size(), violations::toString),
            () -> assertTrue(violations.get(0).message().contains(biome.toString()), violations::toString)
        );
    }
}
