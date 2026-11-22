package biomegraph.solver;

import java.util.List;

import com.google.ortools.sat.CpModel;

import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Everything a constraint needs to add itself to the model; lazy rules register in {@code lazyRules}. */
public record ModelContext(CpModel model, HexLattice lattice, HexGraph graph, CellAssignment cells, RuleSwitches switches, List<LazyRule> lazyRules) {
}
