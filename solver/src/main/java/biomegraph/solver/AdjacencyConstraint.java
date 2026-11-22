package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeId;

/**
 * A cell holding biome A forces each neighbour to hold A or a biome allowed beside A. One switch per
 * biome: per-pair switches would need one constraint per forbidden pair and edge, far too many.
 */
public final class AdjacencyConstraint implements ModelConstraint {

    @Override
    public void apply(ModelContext context) {
        for (int biome = 0; biome < context.cells().biomeCount(); biome++) {
            applyTo(context, biome);
        }
    }

    private static void applyTo(ModelContext context, int biome) {
        BiomeId id = context.cells().biome(biome);
        Set<BiomeId> allowed = context.graph().graph().allowedNeighbours(id);
        Literal rule = context.switches().literal(new RuleSwitch(RuleKind.ADJACENCY, id.toString()));
        for (int cell : context.cells().candidateCells(biome)) {
            restrictNeighbours(context, biome, allowed, rule, cell);
        }
    }

    private static void restrictNeighbours(ModelContext context, int biome, Set<BiomeId> allowed, Literal rule, int cell) {
        Literal[] enforcement = {context.cells().literal(cell, biome), rule};
        for (int neighbour : context.lattice().neighbours(cell)) {
            List<Literal> legal = new ArrayList<>();
            boolean everyOptionLegal = collectLegal(context, biome, allowed, neighbour, legal);
            if (!everyOptionLegal) {
                context.model().addBoolOr(legal).onlyEnforceIf(enforcement);
            }
        }
    }

    /** Fills {@code legal} with the neighbour's legal options; true when every option it has is legal, so no constraint is needed. */
    private static boolean collectLegal(ModelContext context, int biome, Set<BiomeId> allowed, int neighbour, List<Literal> legal) {
        CellAssignment cells = context.cells();
        boolean everyOptionLegal = true;
        for (int other = 0; other < cells.biomeCount(); other++) {
            if (!cells.allows(neighbour, other)) {
                continue;
            }
            if (other == biome || allowed.contains(cells.biome(other))) {
                legal.add(cells.literal(neighbour, other));
            } else {
                everyOptionLegal = false;
            }
        }
        return everyOptionLegal;
    }
}
