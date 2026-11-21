package biomegraph.tier1;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;

/** A requirement needs at least one alternative the biome may legally touch. */
public final class RequiredAllowedCheck implements GraphCheck {

    private static final String NAME = "required-allowed";

    @Override
    public List<Violation> check(HexGraph graph) {
        List<Violation> violations = new ArrayList<>();
        graph.biomes().forEach(biome -> collectUnreachableRequirements(graph, biome, violations));
        return violations;
    }

    private static void collectUnreachableRequirements(HexGraph graph, BiomeNode biome, List<Violation> violations) {
        Set<BiomeId> allowed = graph.graph().allowedNeighbours(biome.id());
        biome.requirements().stream()
            .filter(requirement -> requirement.alternatives().stream().noneMatch(allowed::contains))
            .forEach(requirement -> violations.add(violation(biome, requirement)));
    }

    private static Violation violation(BiomeNode biome, Requirement requirement) {
        return new Violation(NAME, biome.id() + " must touch one of " + requirement.alternatives() + " but may touch none of them");
    }
}
