package biomegraph.solver;

import java.util.Arrays;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeNode;
import biomegraph.graph.ElongatedShape;

/**
 * A biome's perimeter (its cross edges plus map-edge sides, by the side identity) lies between the
 * smallest outline its regions can have and the largest its shape allows. With forbidden pairs
 * holding no edge, a buffer biome whose outline cannot separate its neighbours makes this infeasible.
 */
final class EdgeBalanceFamily implements RelaxationFamily {

    private static final int STRAIGHT_LINE_PER_HEX = 4;
    private static final int STRAIGHT_LINE_PER_REGION = 2;
    private static final int GEOMETRY_SMALLEST_REGION = 1;

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            boundPerimeter(relaxation, switches, biome);
        }
    }

    private static void boundPerimeter(RelaxationModel relaxation, RuleSwitches switches, int biome) {
        BiomeNode node = relaxation.variables().biome(biome);
        PerimeterBounds bounds = PerimeterBounds.of(node.shape(), relaxation.graph().hexCount(node.id()), relaxation.map().cells());
        Literal sizeRule = switches.literal(RuleSwitch.sizeRange(node.id()));
        Literal shapeRule = switches.literal(RuleSwitch.shape(node.id()));
        requireAtMostStraightLines(relaxation, biome);
        requireAtLeastSmallestOutlines(relaxation, biome, bounds.minimumByCells(), bounds.sizeSmallestRegion(), sizeRule);
        if (node.shape() instanceof ElongatedShape) {
            requireAtLeastSmallestOutlines(relaxation, biome, bounds.stretchedByCells(), bounds.sizeSmallestRegion(), sizeRule, shapeRule);
        }
        for (PerimeterBounds.CeilingLine line : bounds.compactCeiling()) {
            requireBelowCeiling(relaxation, biome, line, shapeRule);
        }
    }

    /** Geometry: a region of n hexes has at most 4n + 2 outline edges. */
    private static void requireAtMostStraightLines(RelaxationModel relaxation, int biome) {
        RelaxationVariables variables = relaxation.variables();
        relaxation.model().addLessOrEqual(variables.perimeter(biome), LinearExpr.newBuilder()
            .addTerm(variables.area(biome), STRAIGHT_LINE_PER_HEX).addTerm(variables.copies(biome), STRAIGHT_LINE_PER_REGION));
    }

    /**
     * Regions of 1 hex or more always (under the extra rules, if any); regions of the size minimum or
     * more only while the size rule is on.
     */
    private static void requireAtLeastSmallestOutlines(RelaxationModel relaxation, int biome, int[] perRegion, int sizeSmallest,
                                                       Literal sizeRule, Literal... extraRules) {
        requireAtLeastExtremeSplit(relaxation, biome, perRegion, GEOMETRY_SMALLEST_REGION, extraRules);
        if (sizeSmallest > GEOMETRY_SMALLEST_REGION) {
            Literal[] withSize = Arrays.copyOf(extraRules, extraRules.length + 1);
            withSize[extraRules.length] = sizeRule;
            requireAtLeastExtremeSplit(relaxation, biome, perRegion, sizeSmallest, withSize);
        }
    }

    private static void requireBelowCeiling(RelaxationModel relaxation, int biome, PerimeterBounds.CeilingLine line, Literal shapeRule) {
        RelaxationVariables variables = relaxation.variables();
        relaxation.model().addLessOrEqual(LinearExpr.term(variables.perimeter(biome), line.denominator()),
                LinearExpr.newBuilder().addTerm(variables.area(biome), line.perArea()).addTerm(variables.copies(biome), line.perCopy()))
            .onlyEnforceIf(shapeRule);
    }

    /**
     * perimeter >= (k - 1) * f(s) + f(A - (k - 1) * s). With no guard both constraints always hold; with
     * guards, the rest index is tied to A and k only while they are on, and is otherwise free.
     */
    private static void requireAtLeastExtremeSplit(RelaxationModel relaxation, int biome, int[] perRegion, int smallest, Literal... guards) {
        CpModel model = relaxation.model();
        RelaxationVariables variables = relaxation.variables();
        String name = variables.biome(biome).id() + " smallest " + smallest;
        IntVar rest = model.newIntVar(smallest, relaxation.map().cells(), "rest area " + name);
        IntVar restPerimeter = model.newIntVar(0, Arrays.stream(perRegion).max().orElseThrow(), "rest outline " + name);
        model.addElement(rest, perRegion, restPerimeter);
        model.addEquality(rest, LinearExpr.newBuilder().add(variables.area(biome)).addTerm(variables.copies(biome), -smallest).add(smallest))
            .onlyEnforceIf(guards);
        model.addGreaterOrEqual(variables.perimeter(biome),
                LinearExpr.newBuilder().add(restPerimeter).addTerm(variables.copies(biome), perRegion[smallest]).add(-perRegion[smallest]))
            .onlyEnforceIf(guards);
    }
}
