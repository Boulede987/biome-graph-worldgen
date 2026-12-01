package biomegraph.solver;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.Literal;

import biomegraph.hex.HexCountRange;

/** Every region of a biome is within its size range, so k regions hold between k * min and k * max hexes. */
final class CoverFamily implements RelaxationFamily {

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            boundArea(relaxation, switches, biome);
        }
    }

    private static void boundArea(RelaxationModel relaxation, RuleSwitches switches, int biome) {
        CpModel model = relaxation.model();
        RelaxationVariables variables = relaxation.variables();
        HexCountRange range = relaxation.graph().hexCount(variables.biome(biome).id());
        Literal sizeRule = switches.literal(RuleSwitch.sizeRange(variables.biome(biome).id()));
        model.addGreaterOrEqual(variables.area(biome), LinearExpr.term(variables.copies(biome), range.min())).onlyEnforceIf(sizeRule);
        model.addLessOrEqual(variables.area(biome), LinearExpr.term(variables.copies(biome), range.max())).onlyEnforceIf(sizeRule);
    }
}
