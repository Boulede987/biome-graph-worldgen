package biomegraph.solver;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.ONE_REGION_PER_BIOME;
import static biomegraph.builder.BuilderFixtures.TRIO;
import static biomegraph.builder.BuilderFixtures.TRIO_RADIUS;
import static biomegraph.builder.BuilderFixtures.WITH_COPIES;
import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;

import org.junit.jupiter.api.Test;

import biomegraph.builder.BuildResult;
import biomegraph.builder.BuildSettings;
import biomegraph.builder.Built;
import biomegraph.builder.WorldBuilder;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** A relaxation that rejects a real world would call a working graph impossible. */
class RelaxationSoundnessTest {

    private static final int CHAIN_RADIUS = 5;
    private static final int COAST_RADIUS = 5;
    private static final int SEEDS = 5;
    private static final double SOLVE_SECONDS = 20;
    private static final ElongatedShape LONG_SHORE = new ElongatedShape(1.15);

    /**
     * SEA and an elongated SHORE on the rim, LAND and HILLS kept inland, every biome in copies at
     * radius 5; LAND needs SHORE or HILLS, HILLS needs HILLS (met inside any region of 2+ hexes) or
     * LAND. Every pair may touch, so the builder finishes every seed.
     */
    private static final BiomeGraph COAST = new TinyGraphs()
        .biome(SEA, 100, 3000).biome(SHORE, 400, 800, LONG_SHORE)
        .biome(LAND, 200, 400, TinyGraphs.LOOSE, new Requirement(List.of(SHORE, HILLS)))
        .biome(HILLS, 200, 500, TinyGraphs.LOOSE, new Requirement(List.of(HILLS, LAND)))
        .pair(SEA, SHORE).pair(SEA, LAND).pair(SEA, HILLS).pair(SHORE, LAND).pair(SHORE, HILLS).pair(LAND, HILLS)
        .border(SEA, SHORE).graph();

    @Test
    void worldsWithOneRegionPerBiomeFitTheRelaxation() {
        assertEveryBuiltWorldFits(CHAIN, CHAIN_RADIUS, ONE_REGION_PER_BIOME);
    }

    @Test
    void worldsWithCopiesFitTheRelaxation() {
        assertEveryBuiltWorldFits(TRIO, TRIO_RADIUS, WITH_COPIES);
    }

    @Test
    void coastWorldsWithElongatedAndInlandCopiesFitTheRelaxation() {
        assertEveryBuiltWorldFits(COAST, COAST_RADIUS, WITH_COPIES);
    }

    private static void assertEveryBuiltWorldFits(BiomeGraph graph, int radius, BuildSettings settings) {
        HexGraph hexGraph = HexGraph.of(graph);
        HexLattice lattice = HexLattice.of(radius);
        List<WorldLayout> worlds = builtWorlds(hexGraph, lattice, settings);
        assertEquals(SEEDS, worlds.size(), "every seed must build, or the check covers too few worlds");
        for (WorldLayout world : worlds) {
            CpSolverStatus status = solveWithWorldFixed(hexGraph, lattice, world);
            assertEquals(CpSolverStatus.OPTIMAL, status, "relaxation does not accept a built world (" + status + ")");
        }
    }

    private static List<WorldLayout> builtWorlds(HexGraph graph, HexLattice lattice, BuildSettings settings) {
        List<WorldLayout> worlds = new ArrayList<>();
        for (long seed = 0; seed < SEEDS; seed++) {
            BuildResult result = new WorldBuilder().build(graph, lattice, seed, settings);
            if (result instanceof Built built) {
                worlds.add(built.layout());
            }
        }
        return worlds;
    }

    private static CpSolverStatus solveWithWorldFixed(HexGraph graph, HexLattice lattice, WorldLayout world) {
        RuleCatalog catalog = RuleCatalog.of(graph);
        RelaxationModel relaxation = RelaxationModel.of(graph, lattice.radius(), catalog);
        relaxation.fixRules(catalog.rules());
        LayoutFacts.of(graph, lattice, world).fixInto(relaxation);
        CpSolver solver = new CpSolver();
        solver.getParameters().setNumWorkers(1).setMaxTimeInSeconds(SOLVE_SECONDS);
        return solver.solve(relaxation.model());
    }
}
