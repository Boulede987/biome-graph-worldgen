package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeId;

/**
 * Only border-legal biomes sit on the rim. The rim hexes form a closed ring: held by one biome, that
 * biome has a region covering the whole ring; held by several, two of them touch.
 */
final class BorderRingFamily implements RelaxationFamily {

    private static final int SINGLE_RIM_BIOME = 1;
    private static final int FEWEST_SPLIT_RIM_BIOMES = 2;
    private static final int OFF_RIM = 0;

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        CpModel model = relaxation.model();
        RelaxationVariables variables = relaxation.variables();
        BoolVar singleRimBiome = model.newBoolVar("single rim biome");
        LinearExpr rimBiomes = LinearExpr.sum(onRimLiterals(variables));
        model.addEquality(rimBiomes, SINGLE_RIM_BIOME).onlyEnforceIf(singleRimBiome);
        model.addGreaterOrEqual(rimBiomes, FEWEST_SPLIT_RIM_BIOMES).onlyEnforceIf(singleRimBiome.not());
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            restrictRim(relaxation, switches, biome, singleRimBiome);
        }
        requireRimContact(model, variables, singleRimBiome);
    }

    private static BoolVar[] onRimLiterals(RelaxationVariables variables) {
        BoolVar[] onRim = new BoolVar[variables.biomeCount()];
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            onRim[biome] = variables.onRim(biome);
        }
        return onRim;
    }

    private static void restrictRim(RelaxationModel relaxation, RuleSwitches switches, int biome, BoolVar singleRimBiome) {
        CpModel model = relaxation.model();
        RelaxationVariables variables = relaxation.variables();
        BiomeId biomeId = variables.biome(biome).id();
        if (!relaxation.graph().graph().borderNeighbours().contains(biomeId)) {
            model.addEquality(variables.onRim(biome), OFF_RIM).onlyEnforceIf(switches.literal(RuleSwitch.borderLegality(biomeId)));
        }
        if (relaxation.graph().hexCount(biomeId).max() < relaxation.map().rimCells()) {
            model.addBoolOr(new Literal[] {variables.onRim(biome).not(), singleRimBiome.not()})
                .onlyEnforceIf(switches.literal(RuleSwitch.sizeRange(biomeId)));
        }
    }

    private static void requireRimContact(CpModel model, RelaxationVariables variables, BoolVar singleRimBiome) {
        List<Literal> rimContacts = new ArrayList<>();
        rimContacts.add(singleRimBiome);
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            addRimContacts(model, variables, biome, rimContacts);
        }
        model.addBoolOr(rimContacts);
    }

    private static void addRimContacts(CpModel model, RelaxationVariables variables, int biome, List<Literal> rimContacts) {
        for (int other = biome + 1; other < variables.biomeCount(); other++) {
            rimContacts.add(rimContact(model, variables, biome, other));
        }
    }

    private static BoolVar rimContact(CpModel model, RelaxationVariables variables, int biome, int other) {
        BoolVar both = model.newBoolVar("rim contact " + variables.biome(biome).id() + " / " + variables.biome(other).id());
        model.addImplication(both, variables.onRim(biome));
        model.addImplication(both, variables.onRim(other));
        model.addImplication(both, variables.contact(biome, other));
        return both;
    }
}
