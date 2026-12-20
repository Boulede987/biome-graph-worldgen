package biomegraph.builder;

import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexCountRange;
import biomegraph.layout.ShapeLimits;
import biomegraph.tier1.HexGraph;

/**
 * Weights of every rule a map can break. A forbidden contact or a land hex on the rim is a cost, never a refusal, so the search can pass
 * through bad maps on the way to a good one. Zero cost means the validator's rules hold, given
 * that regions stay connected. Biomes are indexed in graph order.
 */
final class RuleCost {

    static final int CONTACT_WEIGHT = 4;
    static final int RIM_WEIGHT = 4;
    private static final int SIZE_GAP_WEIGHT = 2;
    private static final int PERIMETER_WEIGHT = 1;
    private static final int THIN_HEX_WEIGHT = 2;
    private static final int UNMET_REQUIREMENT_WEIGHT = 10;
    private static final int MISSING_BIOME_WEIGHT = 50;
    /** Stands for the endless ocean outside the map in a requirement's alternatives. */
    private static final int OUTSIDE = -1;

    private final int[][] pairCosts;
    private final int[] rimCosts;
    private final HexCountRange[] hexCounts;
    private final boolean[] compact;
    private final boolean[] thinRule;
    /** Per biome and region size: the largest compact perimeter, or the smallest elongated one. */
    private final int[][] perimeterBounds;
    /** Per biome, per requirement, the alternatives as biome indices or {@link #OUTSIDE}. */
    private final int[][][] requirements;

    RuleCost(HexGraph graph, List<BiomeId> biomes, int cellCount) {
        int count = biomes.size();
        BiomeGraph rules = graph.graph();
        pairCosts = new int[count][count];
        rimCosts = new int[count];
        hexCounts = new HexCountRange[count];
        compact = new boolean[count];
        thinRule = new boolean[count];
        perimeterBounds = new int[count][];
        requirements = new int[count][][];
        for (int biome = 0; biome < count; biome++) {
            pairCosts[biome] = contactRow(rules, biomes, biome);
            readBiome(graph, biomes, biome, cellCount);
        }
    }

    private static int[] contactRow(BiomeGraph rules, List<BiomeId> biomes, int biome) {
        Set<BiomeId> allowedNeighbours = rules.allowedNeighbours(biomes.get(biome));
        int[] row = new int[biomes.size()];
        for (int other = 0; other < row.length; other++) {
            boolean allowed = biome != other && allowedNeighbours.contains(biomes.get(other));
            row[other] = allowed ? 0 : CONTACT_WEIGHT;
        }
        return row;
    }

    private void readBiome(HexGraph graph, List<BiomeId> biomes, int biome, int cellCount) {
        BiomeGraph rules = graph.graph();
        BiomeNode node = rules.node(biomes.get(biome));
        rimCosts[biome] = rules.borderNeighbours().contains(node.id()) ? 0 : RIM_WEIGHT;
        hexCounts[biome] = graph.hexCount(node.id());
        compact[biome] = node.shape() instanceof CompactShape;
        thinRule[biome] = ShapeLimits.needsNeighbourRule(node.shape(), hexCounts[biome]);
        perimeterBounds[biome] = perimeterBounds(node, cellCount);
        requirements[biome] = node.requirements().stream().map(requirement -> alternatives(requirement, node.id(), biomes)).toArray(int[][]::new);
    }

    /** Per hex edge. Same-biome pairs cost too: touching regions merge, so their union is also priced (unionCost). */
    int pairCost(int biome, int other) {
        return pairCosts[biome][other];
    }

    /** Per rim hex of the biome. */
    int rimCost(int biome) {
        return rimCosts[biome];
    }

    /** Counters of one region, as needed to price it inside a union. */
    record Part(int size, int internalEdges, int thinHexes) {
    }

    /**
     * Two touching regions of one biome are one region: the region rules of their union. Thin hexes
     * are the parts' sum, an upper bound (joining only adds same-region neighbours), so the price errs
     * high and still vanishes only with the contact.
     */
    long unionCost(int biome, Part first, Part second, int sharedEdges) {
        int internalEdges = first.internalEdges() + second.internalEdges() + sharedEdges;
        return regionCost(biome, first.size() + second.size(), internalEdges, first.thinHexes() + second.thinHexes());
    }

    /** Size gap, perimeter outside the shape limit and thin hexes; an empty region costs nothing. */
    long regionCost(int biome, int size, int internalEdges, int thinHexes) {
        if (size == 0) {
            return 0;
        }
        HexCountRange range = hexCounts[biome];
        long cost = SIZE_GAP_WEIGHT * (Math.max(0, range.min() - size) + Math.max(0, size - range.max()));
        int perimeter = ShapeLimits.perimeter(size, internalEdges);
        int bound = perimeterBounds[biome][size];
        cost += PERIMETER_WEIGHT * (compact[biome] ? Math.max(0, perimeter - bound) : Math.max(0, bound - perimeter));
        return thinRule[biome] ? cost + THIN_HEX_WEIGHT * thinHexes : cost;
    }

    /** Unmet requirements of one non-empty region. */
    long requirementCost(RegionMap map, int region) {
        int biome = map.biomeOf(region);
        if (requirements[biome].length == 0 || map.size(region) == 0) {
            return 0;
        }
        long cost = 0;
        for (int[] alternatives : requirements[biome]) {
            cost += met(map, region, biome, alternatives) ? 0 : UNMET_REQUIREMENT_WEIGHT;
        }
        return cost;
    }

    long presenceCost(int missingBiomes) {
        return (long) MISSING_BIOME_WEIGHT * missingBiomes;
    }

    boolean allowed(int biome, int other) {
        return pairCosts[biome][other] == 0;
    }

    HexCountRange sizeRange(int biome) {
        return hexCounts[biome];
    }

    /** A region's own biome counts as touched through its internal edges. */
    private static boolean met(RegionMap map, int region, int biome, int[] alternatives) {
        for (int alternative : alternatives) {
            boolean touches = alternative == OUTSIDE ? map.rimHexes(region) > 0
                : map.biomeContacts(region, alternative) > 0 || (alternative == biome && map.internalEdges(region) > 0);
            if (touches) {
                return true;
            }
        }
        return false;
    }

    private static int[] alternatives(Requirement requirement, BiomeId owner, List<BiomeId> biomes) {
        if (requirement.alternatives().isEmpty()) {
            throw new IllegalArgumentException("a requirement of " + owner + " lists no alternative");
        }
        return requirement.alternatives().stream().mapToInt(id -> id.equals(BiomeGraph.BORDER) ? OUTSIDE : indexOf(biomes, id, owner)).toArray();
    }

    private static int indexOf(List<BiomeId> biomes, BiomeId id, BiomeId owner) {
        int index = biomes.indexOf(id);
        if (index < 0) {
            throw new IllegalArgumentException("a requirement of " + owner + " names " + id + ", which is not in the graph");
        }
        return index;
    }

    private static int[] perimeterBounds(BiomeNode node, int cellCount) {
        int[] bounds = new int[cellCount + 1];
        for (int size = 1; size <= cellCount; size++) {
            bounds[size] = switch (node.shape()) {
                case CompactShape shape -> ShapeLimits.largestCompactPerimeter(shape, size);
                case ElongatedShape shape -> ShapeLimits.smallestElongatedPerimeter(shape, size);
            };
        }
        return bounds;
    }
}
