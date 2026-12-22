package biomegraph.graph;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;

/** Rules every {@link BiomeGraph} obeys, whatever built it: known names, no duplicates, no self pairs. */
final class GraphIntegrity {

    private static final String BIOME_ID_FIELD = "id";
    private static final String PAIRS_FIELD = "allowedPairs";
    private static final String REQUIREMENTS_FIELD = "requirements";
    private static final String BORDER_FIELD = "border";
    private static final String SPAWN_FIELD = "spawn";

    private GraphIntegrity() {
    }

    static void check(List<BiomeNode> biomes, List<AllowedPair> allowedPairs, SortedSet<BiomeId> borderNeighbours, SortedSet<BiomeId> spawnBiomes) {
        Set<BiomeId> known = knownBiomes(biomes);
        allowedPairs.forEach(pair -> checkPairNames(pair, known));
        checkNoDuplicatePair(allowedPairs);
        biomes.forEach(biome -> checkRequirementNames(biome, known));
        borderNeighbours.forEach(neighbour -> checkBorderNeighbour(neighbour, known));
        spawnBiomes.forEach(spawn -> requireKnown(spawn, known, SPAWN_FIELD));
    }

    private static Set<BiomeId> knownBiomes(List<BiomeNode> biomes) {
        Set<BiomeId> known = new HashSet<>();
        for (BiomeNode biome : biomes) {
            addKnownBiome(known, biome.id());
        }
        return known;
    }

    private static void addKnownBiome(Set<BiomeId> known, BiomeId id) {
        if (id.equals(BiomeGraph.BORDER)) {
            throw new GraphRuleException(id.toString(), BIOME_ID_FIELD, "is the built-in border, not a declarable biome");
        }
        if (!known.add(id)) {
            throw new GraphRuleException(id.toString(), BIOME_ID_FIELD, "is declared twice");
        }
    }

    private static void checkPairNames(AllowedPair pair, Set<BiomeId> known) {
        if (pair.first().equals(pair.second())) {
            throw new GraphRuleException(pair.first().toString(), PAIRS_FIELD, "pairs a biome with itself; two regions of one biome never touch");
        }
        requireKnown(pair.first(), known, PAIRS_FIELD);
        requireKnown(pair.second(), known, PAIRS_FIELD);
    }

    private static void checkNoDuplicatePair(List<AllowedPair> sortedPairs) {
        for (int index = 1; index < sortedPairs.size(); index++) {
            checkDistinctNeighbours(sortedPairs.get(index - 1), sortedPairs.get(index));
        }
    }

    private static void checkDistinctNeighbours(AllowedPair previous, AllowedPair current) {
        if (previous.compareTo(current) == 0) {
            throw new GraphRuleException(current.first().toString(), PAIRS_FIELD, "pair with " + current.second() + " is listed twice");
        }
    }

    private static void checkRequirementNames(BiomeNode biome, Set<BiomeId> known) {
        for (Requirement requirement : biome.requirements()) {
            requirement.alternatives().forEach(alternative -> checkRequirementAlternative(biome.id(), alternative, known));
        }
    }

    private static void checkRequirementAlternative(BiomeId owner, BiomeId alternative, Set<BiomeId> known) {
        if (!alternative.equals(BiomeGraph.BORDER) && !known.contains(alternative)) {
            throw new GraphRuleException(owner.toString(), REQUIREMENTS_FIELD, "names unknown biome " + alternative);
        }
    }

    private static void checkBorderNeighbour(BiomeId neighbour, Set<BiomeId> known) {
        requireKnown(neighbour, known, BORDER_FIELD);
    }

    private static void requireKnown(BiomeId id, Set<BiomeId> known, String field) {
        if (!known.contains(id)) {
            throw new GraphRuleException(id.toString(), field, "is not a declared biome");
        }
    }
}
