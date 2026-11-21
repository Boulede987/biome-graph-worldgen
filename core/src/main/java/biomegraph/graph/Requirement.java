package biomegraph.graph;

import java.util.HashSet;
import java.util.List;

/** Every region of the owning biome must touch at least one of {@code alternatives}. */
public record Requirement(List<BiomeId> alternatives) {

    public Requirement {
        alternatives = List.copyOf(alternatives);
        if (alternatives.isEmpty()) {
            throw new IllegalArgumentException("a requirement needs at least one alternative");
        }
        if (new HashSet<>(alternatives).size() != alternatives.size()) {
            throw new IllegalArgumentException("a requirement lists a biome twice: " + alternatives);
        }
    }
}
