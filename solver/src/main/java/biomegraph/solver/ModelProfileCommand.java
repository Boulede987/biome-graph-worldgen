package biomegraph.solver;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.google.ortools.sat.ConstraintProto;
import com.google.ortools.sat.CpModelProto;

import biomegraph.hex.HexLattice;
import biomegraph.io.GraphReader;
import biomegraph.tier1.HexGraph;

/**
 * {@code ModelProfileCommand <graph file> <radius> [workers] [wall seconds per solve]}: prints model
 * size per constraint family, then solves with the families added one at a time, so the first family
 * that turns a quick answer into UNKNOWN shows up.
 */
public final class ModelProfileCommand {

    private static final List<ModelConstraint> CUMULATIVE_ORDER = List.of(
        new SizeConstraint(), new ConnectivityConstraint(), new AdjacencyConstraint(), new RequirementConstraint(), new ShapeConstraint()
    );
    private static final int DEFAULT_WORKERS = 6;
    private static final int RANDOM_SEED = 1;
    private static final double DEFAULT_WALL_SECONDS = 120.0;
    // The wall-clock cap decides; the deterministic budget only has to stay out of its way.
    private static final double UNBOUNDED_DETERMINISTIC_BUDGET = 1e9;

    private ModelProfileCommand() {
    }

    public static void main(String[] arguments) throws IOException {
        if (arguments.length < 2) {
            throw new IllegalArgumentException("usage: ModelProfileCommand <graph file> <radius> [workers] [wall seconds per solve]");
        }
        HexGraph graph = HexGraph.of(GraphReader.read(Path.of(arguments[0])));
        HexLattice lattice = HexLattice.of(Integer.parseInt(arguments[1]));
        int workers = arguments.length > 2 ? Integer.parseInt(arguments[2]) : DEFAULT_WORKERS;
        double wallSeconds = arguments.length > 3 ? Double.parseDouble(arguments[3]) : DEFAULT_WALL_SECONDS;
        SolverSettings settings = new SolverSettings(workers, RANDOM_SEED, UNBOUNDED_DETERMINISTIC_BUDGET, wallSeconds);
        for (int familyCount = 1; familyCount <= CUMULATIVE_ORDER.size(); familyCount++) {
            solvePrefix(graph, lattice, CUMULATIVE_ORDER.subList(0, familyCount), settings);
        }
    }

    private static void solvePrefix(HexGraph graph, HexLattice lattice, List<ModelConstraint> families, SolverSettings settings) {
        ModelContext context = FeasibilityModel.build(graph, lattice, families);
        System.out.println("Families: " + families.stream().map(family -> family.getClass().getSimpleName()).toList());
        printConstraintTypes(context.model().model());
        System.out.println("  " + Tier2Command.describe(Tier2Checker.solve(context, settings)));
    }

    private static void printConstraintTypes(CpModelProto proto) {
        Map<String, Integer> countByType = new TreeMap<>();
        for (ConstraintProto constraint : proto.getConstraintsList()) {
            countByType.merge(constraint.getConstraintCase().name(), 1, Integer::sum);
        }
        System.out.printf(Locale.ROOT, "  %,d variables, constraint types %s%n", proto.getVariablesCount(), countByType);
    }
}
