package biomegraph.solver;

import static biomegraph.solver.TinyGraphs.LAND;
import static biomegraph.solver.TinyGraphs.SEA;
import static biomegraph.solver.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Each constraint alone: a forced pattern it forbids is infeasible with it and feasible without it. */
class ConstraintsTest {

    private static final SolverSettings SETTINGS = new SolverSettings(1, 7, 60.0, 120.0);

    @Nested
    class Size {
        private final BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 200).biome(LAND, 100, 100)
            .pair(SEA, LAND).border(SEA).graph();

        @Test
        void aRimLargerThanTheBorderBiomeIsInfeasible() {
            Tier2Result result = solve(graph, 1, List.of(new SizeConstraint()), List.of());

            assertTrue(result instanceof Infeasible infeasible
                && infeasible.conflict().contains(new RuleSwitch(RuleKind.SIZE, SEA.toString())), result::toString);
        }

        @Test
        void withoutTheSizeRuleTheSameMapIsFeasible() {
            assertInstanceOf(Feasible.class, solve(graph, 1, List.of(), List.of()));
        }
    }

    @Nested
    class Connectivity {
        private final BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 173).biome(SHORE, 100, 500).biome(LAND, 100, 100)
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();
        private final List<Force> splitSea = List.of(new Force(0, -1, SEA), new Force(0, 1, SEA));

        @Test
        void twoSeparateSeaCellsAreInfeasible() {
            assertInstanceOf(Infeasible.class, solve(graph, 1, List.of(new SizeConstraint(), new ConnectivityConstraint()), splitSea));
        }

        @Test
        void withoutConnectivityTheSplitIsFeasible() {
            assertInstanceOf(Feasible.class, solve(graph, 1, List.of(new SizeConstraint()), splitSea));
        }
    }

    @Nested
    class Adjacency {
        private final BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 500).biome(SHORE, 100, 500).biome(LAND, 100, 100)
            .pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();

        @Test
        void twoBorderBiomesThatMayNotTouchCannotShareTheRim() {
            Tier2Result result = solve(graph, 1, List.of(new ConnectivityConstraint(), new AdjacencyConstraint()), List.of());

            assertTrue(result instanceof Infeasible infeasible
                && infeasible.conflict().stream().anyMatch(rule -> rule.kind() == RuleKind.ADJACENCY), result::toString);
        }

        @Test
        void withoutTheNeighbourRuleTheyShareIt() {
            assertInstanceOf(Feasible.class, solve(graph, 1, List.of(new ConnectivityConstraint()), List.of()));
        }
    }

    @Nested
    class Shape {
        private final BiomeGraph compactGraph = new TinyGraphs()
            .biome(SEA, 100, 500).biome(LAND, 173, 199, new CompactShape(1.5))
            .pair(SEA, LAND).border(SEA).graph();
        private final BiomeGraph elongatedGraph = new TinyGraphs()
            .biome(SEA, 100, 600).biome(LAND, 200, 223, new ElongatedShape(1.2))
            .pair(SEA, LAND).border(SEA).graph();

        @Test
        void aCompactBiomeCannotBeALine() {
            List<Force> line = List.of(new Force(-1, 0, LAND), new Force(0, 0, LAND), new Force(1, 0, LAND));

            assertInstanceOf(Infeasible.class, solve(compactGraph, 2, List.of(new SizeConstraint(), new ShapeConstraint()), line));
        }

        @Test
        void aCompactBiomeMayBeATriangle() {
            List<Force> triangle = List.of(new Force(-1, 0, LAND), new Force(0, 0, LAND), new Force(-1, 1, LAND));

            assertInstanceOf(Feasible.class, solve(compactGraph, 2, List.of(new SizeConstraint(), new ShapeConstraint()), triangle));
        }

        @Test
        void anElongatedBiomeCannotBeABlob() {
            List<Force> blob = List.of(new Force(0, 0, LAND), new Force(1, 0, LAND), new Force(0, 1, LAND), new Force(1, -1, LAND));

            assertInstanceOf(Infeasible.class, solve(elongatedGraph, 3, List.of(new SizeConstraint(), new ShapeConstraint()), blob));
        }

        @Test
        void anElongatedBiomeMayBeALine() {
            List<Force> line = List.of(new Force(-1, 0, LAND), new Force(0, 0, LAND), new Force(1, 0, LAND), new Force(2, 0, LAND));

            assertInstanceOf(Feasible.class, solve(elongatedGraph, 3, List.of(new SizeConstraint(), new ShapeConstraint()), line));
        }
    }

    @Nested
    class RequirementRule {
        private final BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 500).biome(SHORE, 100, 500)
            .biome(LAND, 100, 100, TinyGraphs.LOOSE, new Requirement(List.of(SHORE)))
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();
        private final List<Force> landSurroundedBySea = List.of(
            new Force(0, 0, LAND),
            new Force(1, 0, SEA), new Force(1, -1, SEA), new Force(0, -1, SEA),
            new Force(-1, 0, SEA), new Force(-1, 1, SEA), new Force(0, 1, SEA));

        @Test
        void landThatMustTouchShoreCannotBeWalledInBySea() {
            Tier2Result result = solve(graph, 2, List.of(new RequirementConstraint()), landSurroundedBySea);

            assertTrue(result instanceof Infeasible infeasible
                && infeasible.conflict().stream().anyMatch(rule -> rule.kind() == RuleKind.REQUIREMENT), result::toString);
        }

        @Test
        void withoutTheRequirementItCanBe() {
            assertInstanceOf(Feasible.class, solve(graph, 2, List.of(), landSurroundedBySea));
        }
    }

    record Force(int column, int row, BiomeId biome) {
    }

    private static Tier2Result solve(BiomeGraph graph, int radius, List<ModelConstraint> constraints, List<Force> forces) {
        HexLattice lattice = HexLattice.of(radius);
        ModelContext context = FeasibilityModel.build(HexGraph.of(graph), lattice, constraints);
        forces.forEach(force -> context.cells().force(lattice.cellAt(force.column(), force.row()), force.biome()));
        return Tier2Checker.solve(context, SETTINGS);
    }
}
