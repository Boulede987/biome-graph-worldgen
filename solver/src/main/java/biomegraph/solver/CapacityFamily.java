package biomegraph.solver;

import java.util.List;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.LinearExprBuilder;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;
import biomegraph.tier1.BoundaryCapacityCheck;

/**
 * Each region needs one outline edge per distinct neighbour its requirements force. The regions and
 * the outside form a planar map, so touching biome pairs (the outside included) number at most
 * 3 * (regions + 1) - 6.
 */
final class CapacityFamily implements RelaxationFamily {

    private static final int EULER_EDGES_PER_FACE = 3;
    private static final int EULER_ALLOWANCE = 6;
    private static final int FEWEST_BIOMES_FOR_EULER_BOUND = 2;

    @Override
    public void apply(RelaxationModel relaxation, RuleSwitches switches) {
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            requireOutlineForNeighbours(relaxation.model(), variables, switches, biome);
        }
        if (variables.biomeCount() >= FEWEST_BIOMES_FOR_EULER_BOUND) {
            boundContacts(relaxation.model(), variables);
        }
    }

    /** A requirement naming the biome itself is met inside the region, at no outline cost, so it is left out of the count. */
    private static void requireOutlineForNeighbours(CpModel model, RelaxationVariables variables, RuleSwitches switches, int biome) {
        BiomeNode node = variables.biome(biome);
        List<Requirement> needingOutline = node.requirements().stream()
            .filter(requirement -> !requirement.alternatives().contains(node.id()))
            .toList();
        if (needingOutline.isEmpty()) {
            return;
        }
        int neighbours = BoundaryCapacityCheck.fewestNeighbours(needingOutline);
        Literal[] requirementRules = needingOutline.stream()
            .map(requirement -> switches.literal(RuleSwitch.requirement(node.id(), requirement)))
            .toArray(Literal[]::new);
        model.addGreaterOrEqual(variables.perimeter(biome), LinearExpr.term(variables.copies(biome), neighbours)).onlyEnforceIf(requirementRules);
    }

    /** At least two biomes plus the outside: three or more faces, where the bound holds. */
    private static void boundContacts(CpModel model, RelaxationVariables variables) {
        LinearExprBuilder touchingPairs = LinearExpr.newBuilder();
        LinearExprBuilder allowance = LinearExpr.newBuilder().add(EULER_EDGES_PER_FACE - EULER_ALLOWANCE);
        for (int biome = 0; biome < variables.biomeCount(); biome++) {
            addBiomeContacts(variables, biome, touchingPairs, allowance);
        }
        model.addLessOrEqual(touchingPairs, allowance);
    }

    private static void addBiomeContacts(RelaxationVariables variables, int biome, LinearExprBuilder touchingPairs, LinearExprBuilder allowance) {
        touchingPairs.add(variables.onRim(biome));
        allowance.addTerm(variables.copies(biome), EULER_EDGES_PER_FACE);
        for (int other = biome + 1; other < variables.biomeCount(); other++) {
            touchingPairs.add(variables.contact(biome, other));
        }
    }
}
