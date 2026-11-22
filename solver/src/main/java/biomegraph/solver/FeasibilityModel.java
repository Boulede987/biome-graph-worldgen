package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;

import com.google.ortools.sat.CpModel;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Builds the Tier 2 model: cell variables plus the chosen constraint families. */
public final class FeasibilityModel {

    public static final List<ModelConstraint> STANDARD = List.of(
        new SizeConstraint(), new ConnectivityConstraint(), new AdjacencyConstraint(), new ShapeConstraint(), new RequirementConstraint()
    );

    private FeasibilityModel() {
    }

    public static ModelContext build(HexGraph graph, HexLattice lattice, List<ModelConstraint> constraints) {
        ModelContext context = cellsOnly(graph, lattice);
        constraints.forEach(constraint -> constraint.apply(context));
        return context;
    }

    /** Cell variables and rule switches, before any constraint family is applied. */
    public static ModelContext cellsOnly(HexGraph graph, HexLattice lattice) {
        OrTools.ensureLoaded();
        CpModel model = new CpModel();
        return new ModelContext(model, lattice, graph, CellAssignment.create(model, graph, lattice), new RuleSwitches(model), new ArrayList<>());
    }
}
