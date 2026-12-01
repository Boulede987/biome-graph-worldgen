package biomegraph.solver;

import java.util.Collections;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;
import biomegraph.tier1.HexGraph;

/** Every switchable rule of a graph; the radius is fixed and has no switch. */
public final class RuleCatalog {

    private final SortedSet<RuleSwitch> rules;

    private RuleCatalog(SortedSet<RuleSwitch> rules) {
        this.rules = Collections.unmodifiableSortedSet(rules);
    }

    public static RuleCatalog of(HexGraph graph) {
        SortedSet<RuleSwitch> rules = new TreeSet<>();
        List<BiomeNode> biomes = graph.biomes();
        for (BiomeNode biome : biomes) {
            addBiomeRules(graph.graph(), biome, rules);
        }
        for (int first = 0; first < biomes.size(); first++) {
            addForbiddenPairs(graph.graph(), biomes, first, rules);
        }
        return new RuleCatalog(rules);
    }

    public SortedSet<RuleSwitch> rules() {
        return rules;
    }

    private static void addBiomeRules(BiomeGraph graph, BiomeNode biome, SortedSet<RuleSwitch> rules) {
        rules.add(RuleSwitch.sizeRange(biome.id()));
        rules.add(RuleSwitch.shape(biome.id()));
        for (Requirement requirement : biome.requirements()) {
            rules.add(RuleSwitch.requirement(biome.id(), requirement));
        }
        if (!graph.borderNeighbours().contains(biome.id())) {
            rules.add(RuleSwitch.borderLegality(biome.id()));
        }
    }

    private static void addIfForbidden(BiomeId biome, BiomeId other, SortedSet<BiomeId> allowed, SortedSet<RuleSwitch> rules) {
        if (!allowed.contains(other)) {
            rules.add(RuleSwitch.forbiddenPair(biome, other));
        }
    }

    private static void addForbiddenPairs(BiomeGraph graph, List<BiomeNode> biomes, int first, SortedSet<RuleSwitch> rules) {
        BiomeId biome = biomes.get(first).id();
        SortedSet<BiomeId> allowed = graph.allowedNeighbours(biome);
        for (int second = first + 1; second < biomes.size(); second++) {
            addIfForbidden(biome, biomes.get(second).id(), allowed, rules);
        }
    }
}
