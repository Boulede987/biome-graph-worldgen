package biomegraph.solver;

import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.LinearExprBuilder;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;

/**
 * Forbidden pairs share no edge. Every region of a biome touches one alternative of each
 * requirement, so the biome has at least one edge per region toward the alternatives.
 */
final class ContactFamily implements RelaxationFamily {

    private static final int NO_EDGES = 0;

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            applyBiome(relaxation, switches, biome);
        }
    }

    private static void applyBiome(RelaxationModel relaxation, RuleSwitches switches, int biome) {
        RelaxationVariables variables = relaxation.variables();
        for (int other = biome + 1; other < variables.biomeCount(); other++) {
            forbidUnlessAllowed(relaxation, switches, biome, other);
        }
        for (Requirement requirement : variables.biome(biome).requirements()) {
            requireTouch(relaxation, switches, biome, requirement);
        }
    }

    private static void forbidUnlessAllowed(RelaxationModel relaxation, RuleSwitches switches, int biome, int other) {
        RelaxationVariables variables = relaxation.variables();
        BiomeId biomeId = variables.biome(biome).id();
        BiomeId otherId = variables.biome(other).id();
        if (!relaxation.graph().graph().allowedNeighbours(biomeId).contains(otherId)) {
            relaxation.model().addEquality(variables.edges(biome, other), NO_EDGES)
                .onlyEnforceIf(switches.literal(RuleSwitch.forbiddenPair(biomeId, otherId)));
        }
    }

    private static void requireTouch(RelaxationModel relaxation, RuleSwitches switches, int biome, Requirement requirement) {
        RelaxationVariables variables = relaxation.variables();
        BiomeId biomeId = variables.biome(biome).id();
        LinearExprBuilder touching = LinearExpr.newBuilder();
        for (BiomeId alternative : requirement.alternatives()) {
            addTouchingEdges(variables, biome, alternative, touching);
        }
        relaxation.model().addGreaterOrEqual(touching, variables.copies(biome))
            .onlyEnforceIf(switches.literal(RuleSwitch.requirement(biomeId, requirement)));
    }

    /**
     * Own biome as an alternative: a region of 2+ hexes meets it through a same-biome neighbour, and
     * has an inner edge for it; a 1-hex region has none and must use another alternative.
     */
    private static void addTouchingEdges(RelaxationVariables variables, int biome, BiomeId alternative, LinearExprBuilder touching) {
        if (alternative.equals(BiomeGraph.BORDER)) {
            touching.add(variables.outside(biome));
        } else if (alternative.equals(variables.biome(biome).id())) {
            touching.add(variables.inner(biome));
        } else {
            touching.add(variables.edges(biome, variables.indexOf(alternative)));
        }
    }
}
