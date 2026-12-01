package biomegraph.tier1;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.Perimeter;

/**
 * Each distinct biome a region must touch needs at least one outline edge, so the fewest distinct
 * biomes satisfying every requirement must fit the largest outline the region's shape allows.
 */
public final class BoundaryCapacityCheck implements GraphCheck {

    private static final String NAME = "boundary-capacity";

    @Override
    public List<Violation> check(HexGraph graph) {
        List<Violation> violations = new ArrayList<>();
        for (BiomeNode biome : graph.biomes()) {
            checkBiome(biome, graph.hexCount(biome.id()), violations);
        }
        return violations;
    }

    private static void checkBiome(BiomeNode biome, HexCountRange range, List<Violation> violations) {
        if (range.isEmpty() || biome.requirements().isEmpty()) {
            return;
        }
        int neighboursNeeded = fewestNeighbours(biome.requirements());
        int capacity = largestOutline(biome, range.max());
        if (neighboursNeeded > capacity) {
            violations.add(new Violation(NAME, biome.id() + " must touch at least " + neighboursNeeded
                + " distinct biomes, but its largest region (" + range.max() + " hexes) has at most " + capacity + " outline edges"));
        }
    }

    private static int largestOutline(BiomeNode biome, int cells) {
        return switch (biome.shape()) {
            case CompactShape compact -> (int) Math.floor(compact.maxPerimeterRatio() * Perimeter.minimum(cells));
            case ElongatedShape elongated -> Perimeter.straightLine(cells);
        };
    }

    /** Fewest distinct neighbours (the border included) that meet every requirement; exact search, requirement lists are short. */
    public static int fewestNeighbours(List<Requirement> requirements) {
        return fewestNeighbours(requirements, 0, new HashSet<>());
    }

    private static int fewestNeighbours(List<Requirement> requirements, int index, Set<BiomeId> chosen) {
        if (index == requirements.size()) {
            return chosen.size();
        }
        List<BiomeId> alternatives = requirements.get(index).alternatives();
        if (alternatives.stream().anyMatch(chosen::contains)) {
            return fewestNeighbours(requirements, index + 1, chosen);
        }
        int best = Integer.MAX_VALUE;
        for (BiomeId alternative : alternatives) {
            best = Math.min(best, sizeWith(requirements, index, chosen, alternative));
        }
        return best;
    }

    private static int sizeWith(List<Requirement> requirements, int index, Set<BiomeId> chosen, BiomeId alternative) {
        chosen.add(alternative);
        int size = fewestNeighbours(requirements, index + 1, chosen);
        chosen.remove(alternative);
        return size;
    }
}
