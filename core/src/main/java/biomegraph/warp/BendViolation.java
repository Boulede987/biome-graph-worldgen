package biomegraph.warp;

import biomegraph.graph.BiomeId;

/** One change a bend made that the world may not have: which rule, which biome, and where or by how much. */
public record BendViolation(BendRule rule, BiomeId biome, String detail) {

    @Override
    public String toString() {
        return rule + " " + biome + ": " + detail;
    }
}
