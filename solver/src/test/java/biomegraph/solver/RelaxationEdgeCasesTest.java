package biomegraph.solver;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Cases the review found where the relaxation could call a working graph impossible. */
class RelaxationEdgeCasesTest {

    private static final int SMALL_RADIUS = 2;
    private static final int RIM_DISTANCE = 1;
    private static final int CENTRE_DISTANCE = SMALL_RADIUS + 1;
    private static final int ONE_HEX = 100;
    private static final int ANY_SIZE = 2000;
    private static final int ONE_HEX_MAP_RADIUS = 1;
    private static final int HEXES_AT_RADIUS_ONE = 7;
    private static final double SOLVE_SECONDS = 20;
    /** No region on a radius-2 map can reach 50 times the smallest outline. */
    private static final ElongatedShape FAR_TOO_LONG = new ElongatedShape(50.0);

    /** LayoutValidator counts a same-biome neighbour as meeting "LAND needs LAND or HILLS". */
    @Test
    void aRequirementNamingItsOwnBiomeIsMetByTheRegionItself() {
        Requirement landOrHills = new Requirement(List.of(LAND, HILLS));
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX, ANY_SIZE).biome(LAND, ONE_HEX, ANY_SIZE, TinyGraphs.LOOSE, landOrHills).biome(HILLS, ONE_HEX, ANY_SIZE)
            .pair(SEA, LAND).pair(SEA, HILLS).pair(LAND, HILLS).border(SEA, LAND).graph();
        HexLattice lattice = HexLattice.of(SMALL_RADIUS);
        WorldLayout world = landPairOnRimHillsAtCentre(lattice);
        assertEquals(List.of(), LayoutValidator.violations(HexGraph.of(graph), world), "hand-made world must be valid");

        CpSolverStatus status = solveWithWorldFixed(HexGraph.of(graph), lattice, world);

        assertEquals(CpSolverStatus.OPTIMAL, status);
    }

    @Test
    void radiusZeroIsRejected() {
        HexGraph graph = HexGraph.of(new TinyGraphs().biome(SEA, ONE_HEX, ANY_SIZE).border(SEA).graph());

        assertThrows(IllegalArgumentException.class, () -> RelaxationModel.of(graph, 0, RuleCatalog.of(graph)));
    }

    @Test
    void moreBiomesThanHexesIsImpossibleWhateverTheRules() {
        TinyGraphs builder = new TinyGraphs();
        List<BiomeId> biomes = IntStream.rangeClosed(1, HEXES_AT_RADIUS_ONE + 1).mapToObj(index -> BiomeId.parse("test:biome" + index)).toList();
        biomes.forEach(biome -> builder.biome(biome, ONE_HEX, ANY_SIZE));
        builder.border(biomes.toArray(BiomeId[]::new));

        ConflictOutcome outcome = new ConflictSearch().search(HexGraph.of(builder.graph()), ONE_HEX_MAP_RADIUS, SolverSettings.EDITOR_CHECK);

        assertInstanceOf(ImpossibleAtRadius.class, outcome);
    }

    /** With the shape rule off, an elongated ratio no region can reach must not matter. */
    @Test
    void switchingAnUnreachableShapeOffRelaxesIt() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX, ANY_SIZE).biome(SHORE, ONE_HEX, ANY_SIZE, FAR_TOO_LONG)
            .pair(SEA, SHORE).border(SEA, SHORE).graph();
        HexGraph hexGraph = HexGraph.of(graph);
        RuleCatalog catalog = RuleCatalog.of(hexGraph);
        SortedSet<RuleSwitch> allButShape = new TreeSet<>(catalog.rules());
        allButShape.remove(RuleSwitch.shape(SHORE));
        RelaxationModel relaxation = RelaxationModel.of(hexGraph, SMALL_RADIUS, catalog);
        relaxation.fixRules(allButShape);

        CpSolverStatus status = solve(relaxation);

        assertEquals(CpSolverStatus.OPTIMAL, status);
    }

    /** SEA everywhere, HILLS at the centre, LAND on two neighbouring rim hexes: LAND never touches HILLS. */
    private static WorldLayout landPairOnRimHillsAtCentre(HexLattice lattice) {
        List<BiomeId> biomeByCell = new ArrayList<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            biomeByCell.add(lattice.distanceFromOutside(cell) == CENTRE_DISTANCE ? HILLS : SEA);
        }
        int firstLand = firstRimCell(lattice);
        biomeByCell.set(firstLand, LAND);
        biomeByCell.set(rimNeighbour(lattice, firstLand), LAND);
        return new WorldLayout(lattice.radius(), biomeByCell);
    }

    private static int firstRimCell(HexLattice lattice) {
        return IntStream.range(0, lattice.cellCount()).filter(cell -> lattice.distanceFromOutside(cell) == RIM_DISTANCE).findFirst().orElseThrow();
    }

    private static int rimNeighbour(HexLattice lattice, int cell) {
        for (int neighbour : lattice.neighbours(cell)) {
            if (lattice.distanceFromOutside(neighbour) == RIM_DISTANCE) {
                return neighbour;
            }
        }
        throw new IllegalStateException("rim cell " + cell + " has no rim neighbour");
    }

    private static CpSolverStatus solveWithWorldFixed(HexGraph graph, HexLattice lattice, WorldLayout world) {
        RuleCatalog catalog = RuleCatalog.of(graph);
        RelaxationModel relaxation = RelaxationModel.of(graph, lattice.radius(), catalog);
        relaxation.fixRules(catalog.rules());
        LayoutFacts.of(graph, lattice, world).fixInto(relaxation);
        return solve(relaxation);
    }

    private static CpSolverStatus solve(RelaxationModel relaxation) {
        CpSolver solver = new CpSolver();
        solver.getParameters().setNumWorkers(1).setMaxTimeInSeconds(SOLVE_SECONDS);
        return solver.solve(relaxation.model());
    }
}
