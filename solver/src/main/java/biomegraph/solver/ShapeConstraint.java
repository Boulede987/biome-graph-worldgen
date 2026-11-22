package biomegraph.solver;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.LinearExprBuilder;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.ShapeProfile;
import biomegraph.hex.HexEdge;
import biomegraph.hex.Perimeter;

/**
 * Perimeter P = 6 * size - 2 * internal edges, so outside edges count as outline. The ratio bound
 * depends on size, looked up in a table indexed by the size variable. Compact regions also need
 * every hex to have at least two neighbours of the same region.
 */
public final class ShapeConstraint implements ModelConstraint {

    private static final int SIDES = 6;
    private static final int SIDES_PER_INTERNAL_EDGE = 2;
    private static final int SMALLEST_REGION_WITH_NEIGHBOUR_RULE = 3;
    private static final int SAME_REGION_NEIGHBOURS = 2;
    // Float noise must not round an exact bound the wrong way.
    private static final double ROUNDING_TOLERANCE = 1e-9;

    @Override
    public void apply(ModelContext context) {
        for (int biome = 0; biome < context.cells().biomeCount(); biome++) {
            applyTo(context, biome);
        }
    }

    private static void applyTo(ModelContext context, int biome) {
        BiomeId id = context.cells().biome(biome);
        ShapeProfile shape = context.graph().graph().node(id).shape();
        Literal rule = context.switches().literal(new RuleSwitch(RuleKind.SHAPE, id.toString()));
        boolean exactInternalEdges = shape instanceof ElongatedShape;
        LinearExpr perimeter = perimeter(context, biome, exactInternalEdges);
        switch (shape) {
            case CompactShape compact -> {
                context.model().addLessOrEqual(perimeter, bound(context, biome, boundTable(context, compact.maxPerimeterRatio(), false))).onlyEnforceIf(rule);
                addNeighbourRule(context, biome, rule);
            }
            case ElongatedShape elongated ->
                context.model().addGreaterOrEqual(perimeter, bound(context, biome, boundTable(context, elongated.minPerimeterRatio(), true))).onlyEnforceIf(rule);
        }
    }

    /** bound = table[size]; the variable's domain spans the whole table so no size is cut off by it. */
    private static IntVar bound(ModelContext context, int biome, long[] table) {
        IntVar bound = context.model().newIntVar(0, Arrays.stream(table).max().orElse(0), "");
        context.model().addElement(context.cells().size(biome), table, bound);
        return bound;
    }

    /**
     * Counts internal edges with indicators. For an upper bound on P an indicator may only be 1 when
     * both ends belong to the biome; for a lower bound it must also be 1 whenever both do.
     */
    private static LinearExpr perimeter(ModelContext context, int biome, boolean exactInternalEdges) {
        CellAssignment cells = context.cells();
        LinearExprBuilder perimeter = LinearExpr.newBuilder().addTerm(cells.size(biome), SIDES);
        for (HexEdge edge : context.lattice().edges()) {
            if (cells.allows(edge.first(), biome) && cells.allows(edge.second(), biome)) {
                perimeter.addTerm(internalEdge(context.model(), cells.literal(edge.first(), biome), cells.literal(edge.second(), biome), exactInternalEdges),
                    -SIDES_PER_INTERNAL_EDGE);
            }
        }
        return perimeter.build();
    }

    private static BoolVar internalEdge(CpModel model, BoolVar first, BoolVar second, boolean exact) {
        BoolVar internal = model.newBoolVar("");
        model.addImplication(internal, first);
        model.addImplication(internal, second);
        if (exact) {
            model.addBoolOr(new Literal[] {first.not(), second.not(), internal});
        }
        return internal;
    }

    /** Bound per region size n: floor(ratio * P_min(n)) for an upper bound, ceil for a lower one; 0 for n = 0. */
    private static long[] boundTable(ModelContext context, double ratio, boolean lowerBound) {
        long[] table = new long[context.cells().cellCount() + 1];
        for (int cells = 1; cells < table.length; cells++) {
            double bound = ratio * Perimeter.minimum(cells);
            table[cells] = lowerBound ? (long) Math.ceil(bound - ROUNDING_TOLERANCE) : (long) Math.floor(bound + ROUNDING_TOLERANCE);
        }
        return table;
    }

    private static void addNeighbourRule(ModelContext context, int biome, Literal rule) {
        BiomeId id = context.cells().biome(biome);
        if (context.graph().hexCount(id).min() < SMALLEST_REGION_WITH_NEIGHBOUR_RULE) {
            return;
        }
        for (int cell : context.cells().candidateCells(biome)) {
            requireSameRegionNeighbours(context, biome, rule, cell);
        }
    }

    private static void requireSameRegionNeighbours(ModelContext context, int biome, Literal rule, int cell) {
        CellAssignment cells = context.cells();
        List<BoolVar> sameBiome = new ArrayList<>();
        for (int neighbour : context.lattice().neighbours(cell)) {
            if (cells.allows(neighbour, biome)) {
                sameBiome.add(cells.literal(neighbour, biome));
            }
        }
        context.model().addGreaterOrEqual(LinearExpr.sum(sameBiome.toArray(BoolVar[]::new)), SAME_REGION_NEIGHBOURS)
            .onlyEnforceIf(new Literal[] {cells.literal(cell, biome), rule});
    }
}
