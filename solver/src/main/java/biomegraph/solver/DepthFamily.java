package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.Literal;

import biomegraph.hex.HexagonMap;

/**
 * A biome's closest hex off the rim has a neighbour one step nearer the outside, of a biome it
 * touches; and every biome at depth >= d fits in the hexes that far inside. Depth follows the
 * contacts, so it moves with the forbidden-pair and border-legality switches.
 */
final class DepthFamily implements RelaxationFamily {

    private static final int FIRST_INNER_DEPTH = 2;
    private static final int ONE_STEP_NEARER = -1;
    private static final int NO_DEEP_AREA = 0;

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            relaxation.model().addBoolOr(nearerContactsOf(relaxation.model(), variables, biome));
        }
        for (int depth = FIRST_INNER_DEPTH; depth <= deepestDepth(relaxation); depth++) {
            fitDeepBiomes(relaxation, depth);
        }
    }

    /** The centre hex of a radius-R map is R + 1 steps from the outside. */
    private static int deepestDepth(RelaxationModel relaxation) {
        return relaxation.map().radius() + 1;
    }

    /** On the rim, or touching some biome one step nearer the outside. */
    private static List<Literal> nearerContactsOf(CpModel model, RelaxationVariables variables, int biome) {
        List<Literal> nearerContacts = new ArrayList<>();
        nearerContacts.add(variables.onRim(biome));
        for (int other = 0; other < variables.biomeCount(); other++) {
            if (other != biome) {
                nearerContacts.add(nearerContact(model, variables, biome, other));
            }
        }
        return nearerContacts;
    }

    private static BoolVar nearerContact(CpModel model, RelaxationVariables variables, int biome, int other) {
        BoolVar nearer = model.newBoolVar(variables.biome(other).id() + " nearer than " + variables.biome(biome).id());
        model.addImplication(nearer, variables.contact(biome, other));
        model.addLessOrEqual(LinearExpr.term(variables.depth(other), 1), LinearExpr.affine(variables.depth(biome), 1, ONE_STEP_NEARER))
            .onlyEnforceIf(nearer);
        return nearer;
    }

    private static void fitDeepBiomes(RelaxationModel relaxation, int depth) {
        RelaxationVariables variables = relaxation.variables();
        IntVar[] deepArea = new IntVar[variables.biomeCount()];
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            deepArea[biome] = areaIfAtLeast(relaxation.model(), variables, biome, depth, relaxation.map().cells());
        }
        relaxation.model().addLessOrEqual(LinearExpr.sum(deepArea), HexagonMap.cellsAtDistanceAtLeast(relaxation.map().radius(), depth));
    }

    private static IntVar areaIfAtLeast(CpModel model, RelaxationVariables variables, int biome, int depth, int cells) {
        String name = variables.biome(biome).id() + " at depth " + depth;
        BoolVar deep = model.newBoolVar("deep " + name);
        model.addGreaterOrEqual(variables.depth(biome), depth).onlyEnforceIf(deep);
        model.addLessOrEqual(variables.depth(biome), depth - 1).onlyEnforceIf(deep.not());
        IntVar deepArea = model.newIntVar(NO_DEEP_AREA, cells, "area " + name);
        model.addEquality(deepArea, variables.area(biome)).onlyEnforceIf(deep);
        model.addEquality(deepArea, NO_DEEP_AREA).onlyEnforceIf(deep.not());
        return deepArea;
    }
}
