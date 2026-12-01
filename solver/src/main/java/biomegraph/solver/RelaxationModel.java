package biomegraph.solver;

import java.util.List;
import java.util.SortedSet;

import com.google.ortools.sat.CpModel;

import biomegraph.tier1.HexGraph;

/**
 * The graph at a fixed radius as a model without hex positions. Every constraint holds in any valid
 * world, so an infeasible model proves the graph impossible at that radius; a feasible one proves
 * nothing. Single use: set the rules once (fixed or assumed), then solve.
 */
public final class RelaxationModel {

    /** Radius 0 is one hex with six map-edge sides, outside the rim identities. */
    private static final int SMALLEST_RADIUS = 1;
    private static final List<RelaxationFamily> FAMILIES = List.of(
        new CoverFamily(), new DepthFamily(), new BorderRingFamily(), new ContactFamily(), new CapacityFamily(), new EdgeBalanceFamily());

    private final CpModel model;
    private final HexGraph graph;
    private final MapGeometry map;
    private final RelaxationVariables variables;
    private final RuleSwitches switches;
    private boolean rulesSet;

    private RelaxationModel(CpModel model, HexGraph graph, MapGeometry map, RelaxationVariables variables, RuleSwitches switches) {
        this.model = model;
        this.graph = graph;
        this.map = map;
        this.variables = variables;
        this.switches = switches;
    }

    public static RelaxationModel of(HexGraph graph, int radius, RuleCatalog catalog) {
        if (radius < SMALLEST_RADIUS) {
            throw new IllegalArgumentException("the relaxation needs radius >= " + SMALLEST_RADIUS + ", got " + radius);
        }
        OrTools.ensureLoaded();
        CpModel model = new CpModel();
        MapGeometry map = MapGeometry.of(radius);
        RelaxationModel relaxation = new RelaxationModel(model, graph, map,
            RelaxationVariables.define(model, graph.biomes(), map), new RuleSwitches(model, catalog));
        for (RelaxationFamily family : FAMILIES) {
            family.apply(relaxation, relaxation.switches);
        }
        return relaxation;
    }

    public CpModel model() {
        return model;
    }

    public HexGraph graph() {
        return graph;
    }

    public RelaxationVariables variables() {
        return variables;
    }

    MapGeometry map() {
        return map;
    }

    /** The kept rules on, every other rule off; no assumptions, so CP-SAT may use several workers. */
    public void fixRules(SortedSet<RuleSwitch> kept) {
        markRulesSet();
        switches.fix(model, kept);
    }

    /** Every rule an assumption, so an infeasible solve names a subset; CP-SAT then runs one worker. */
    public void assumeAllRules() {
        markRulesSet();
        model.addAssumptions(switches.all());
    }

    List<RuleSwitch> rulesOf(List<Integer> literalIndices) {
        return switches.rulesOf(literalIndices);
    }

    private void markRulesSet() {
        if (rulesSet) {
            throw new IllegalStateException("rules already set on this relaxation at radius " + map.radius() + "; build a new one per solve");
        }
        rulesSet = true;
    }
}
