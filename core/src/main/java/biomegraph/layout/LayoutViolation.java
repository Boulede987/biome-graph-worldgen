package biomegraph.layout;

import biomegraph.graph.BiomeId;

/** One broken rule: which kind, which biome, and where or by how much. */
public record LayoutViolation(RuleKind rule, BiomeId biome, String detail) {

    @Override
    public String toString() {
        return rule + " " + biome + ": " + detail;
    }
}
