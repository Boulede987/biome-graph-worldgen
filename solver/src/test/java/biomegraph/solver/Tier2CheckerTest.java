package biomegraph.solver;

import static biomegraph.solver.TinyGraphs.LAND;
import static biomegraph.solver.TinyGraphs.SEA;
import static biomegraph.solver.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.CompactShape;
import biomegraph.graph.Requirement;
import biomegraph.io.GraphReader;

class Tier2CheckerTest {

    private static final SolverSettings ONE_WORKER = new SolverSettings(1, 7, 60.0, 120.0);

    @Test
    void aSolvableGraphGivesALayoutTheValidatorAccepts() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 300, 500, new CompactShape(1.5))
            .biome(SHORE, 200, 400, new CompactShape(1.5))
            .biome(LAND, 200, 400, new CompactShape(1.5), new Requirement(List.of(SHORE)))
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();

        Tier2Result result = new Tier2Checker().check(graph, 3, ONE_WORKER);

        Feasible feasible = assertInstanceOf(Feasible.class, result);
        assertEquals(List.of(), LayoutValidator.violations(graph, feasible.layout()));
    }

    @Test
    void anImpossibleGraphNamesTheConflictingRules() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 200).biome(SHORE, 100, 100)
            .pair(SEA, SHORE).border(SEA, SHORE).graph();

        Tier2Result result = new Tier2Checker().check(graph, 1, ONE_WORKER);

        Infeasible infeasible = assertInstanceOf(Infeasible.class, result);
        assertTrue(infeasible.conflict().containsAll(Set.of(new RuleSwitch(RuleKind.SIZE, SEA.toString()), new RuleSwitch(RuleKind.SIZE, SHORE.toString()))),
            infeasible::toString);
    }

    @Test
    void aTinyBudgetOnTheRealGraphIsUnknown() throws Exception {
        BiomeGraph graph = GraphReader.read(Path.of("../graphs/biome-graph.json"));

        Tier2Result result = new Tier2Checker().check(graph, 23, new SolverSettings(1, 7, 1e-6, 120.0));

        assertInstanceOf(Unknown.class, result);
    }

    @Test
    void rulesInTheConflictAreSorted() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SHORE, 100, 100).biome(SEA, 100, 200)
            .pair(SEA, SHORE).border(SEA, SHORE).graph();

        Infeasible infeasible = assertInstanceOf(Infeasible.class, new Tier2Checker().check(graph, 1, ONE_WORKER));

        assertTrue(infeasible.conflict().equals(infeasible.conflict().stream().sorted().toList()));
    }
}
