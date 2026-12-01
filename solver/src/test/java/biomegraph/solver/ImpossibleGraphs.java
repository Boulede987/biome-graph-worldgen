package biomegraph.solver;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;

/**
 * One graph per relaxation family, impossible at radius 2 (19 hexes, 12 on the rim, 7 inside), with
 * the one minimal set of rules that conflicts. Widths are in blocks; a region W blocks wide holds
 * ceil((min / 100)^2) to floor((max / 100)^2) hexes.
 */
final class ImpossibleGraphs {

    static final int RADIUS = 2;

    /** An impossible graph, the rules expected back, and whether Tier 1 already rejects it at {@link #RADIUS}. */
    record Case(String family, BiomeGraph graph, List<RuleSwitch> conflict, boolean failsTier1) {

        @Override
        public String toString() {
            return family;
        }
    }

    /** 1 hex at least or at most. */
    private static final int ONE_HEX_WIDTH = 100;
    /** 9 hexes at least or at most. */
    private static final int NINE_HEX_WIDTH = 300;
    /** At least 11 hexes as a minimum (3.2^2 = 10.24, rounded up). */
    private static final int ELEVEN_HEX_MINIMUM_WIDTH = 320;
    /** At most 16 hexes. */
    private static final int SIXTEEN_HEX_WIDTH = 400;
    private static final int ANY_SIZE_WIDTH = 2000;
    private static final int OUTER_BIOMES = 8;
    private static final double UNREACHABLE_OUTLINE_RATIO = 3.0;
    /** No elongated region of 19 hexes or fewer reaches 3 times the smallest outline. */
    private static final ElongatedShape UNREACHABLY_LONG = new ElongatedShape(UNREACHABLE_OUTLINE_RATIO);

    private ImpossibleGraphs() {
    }

    static List<Case> all() {
        return List.of(cover(), depth(), borderRing(), contact(), capacity(), edgeBalance());
    }

    static Case named(String family) {
        return all().stream().filter(impossible -> impossible.family().equals(family)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("no impossible graph for family " + family));
    }

    /** At least 11 + 9 hexes on a 19-hex map. */
    private static Case cover() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ELEVEN_HEX_MINIMUM_WIDTH, ANY_SIZE_WIDTH).biome(LAND, NINE_HEX_WIDTH, ANY_SIZE_WIDTH)
            .pair(SEA, LAND).border(SEA, LAND).graph();
        return new Case("cover", graph, List.of(RuleSwitch.sizeRange(LAND), RuleSwitch.sizeRange(SEA)), true);
    }

    /** LAND may not sit on the rim, so its 9 hexes must fit in the 7 inner ones. */
    private static Case depth() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX_WIDTH, ANY_SIZE_WIDTH).biome(LAND, NINE_HEX_WIDTH, SIXTEEN_HEX_WIDTH)
            .pair(SEA, LAND).border(SEA).graph();
        return new Case("depth", graph, List.of(RuleSwitch.sizeRange(LAND), RuleSwitch.borderLegality(LAND)), true);
    }

    /** SEA is the only biome allowed on the rim, so one SEA region must cover all 12 rim hexes, but SEA regions hold at most 9. */
    private static Case borderRing() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX_WIDTH, NINE_HEX_WIDTH).biome(LAND, ONE_HEX_WIDTH, ANY_SIZE_WIDTH)
            .pair(SEA, LAND).border(SEA).graph();
        return new Case("border ring", graph, List.of(RuleSwitch.sizeRange(SEA), RuleSwitch.borderLegality(LAND)), true);
    }

    /** LAND must touch HILLS, which it may not. */
    private static Case contact() {
        Requirement landNeedsHills = new Requirement(List.of(HILLS));
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX_WIDTH, ANY_SIZE_WIDTH).biome(LAND, ONE_HEX_WIDTH, ANY_SIZE_WIDTH, TinyGraphs.LOOSE, landNeedsHills)
            .biome(HILLS, ONE_HEX_WIDTH, ANY_SIZE_WIDTH)
            .pair(SEA, LAND).pair(SEA, HILLS).border(SEA).graph();
        return new Case("contact", graph, List.of(RuleSwitch.forbiddenPair(LAND, HILLS), RuleSwitch.requirement(LAND, landNeedsHills)), true);
    }

    /**
     * One-hex LAND regions must touch one of every two of 8 biomes, so 7 distinct neighbours, but a hex
     * has 6 sides. Tier 1 passes: it caps a compact outline by the shape ratio (LOOSE, 10 times the
     * smallest), not by the 6 sides of one hex. The per-requirement edge counts alone allow it: two
     * LAND regions with one edge to each of the 8 meet every pair twice.
     */
    private static Case capacity() {
        List<BiomeId> outer = outerBiomes();
        List<Requirement> eitherOfTwo = eitherOfEveryTwo(outer);
        TinyGraphs builder = new TinyGraphs().biome(LAND, ONE_HEX_WIDTH, ONE_HEX_WIDTH, TinyGraphs.LOOSE, eitherOfTwo.toArray(Requirement[]::new));
        for (BiomeId biome : outer) {
            builder.biome(biome, ONE_HEX_WIDTH, ANY_SIZE_WIDTH).pair(LAND, biome);
        }
        allPairs(builder, outer);
        builder.border(LAND).border(outer.toArray(BiomeId[]::new));
        List<RuleSwitch> conflict = new ArrayList<>();
        eitherOfTwo.forEach(requirement -> conflict.add(RuleSwitch.requirement(LAND, requirement)));
        conflict.add(RuleSwitch.sizeRange(LAND));
        return new Case("capacity", builder.graph(), conflict.stream().sorted().toList(), false);
    }

    /** SHORE's outline must reach 3 times the smallest; on a 19-hex map not even a straight line of 19 hexes does. */
    private static Case edgeBalance() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, ONE_HEX_WIDTH, ANY_SIZE_WIDTH).biome(SHORE, ONE_HEX_WIDTH, SIXTEEN_HEX_WIDTH, UNREACHABLY_LONG)
            .pair(SEA, SHORE).border(SEA, SHORE).graph();
        return new Case("edge balance", graph, List.of(RuleSwitch.shape(SHORE)), true);
    }

    private static List<BiomeId> outerBiomes() {
        return IntStream.rangeClosed(1, OUTER_BIOMES).mapToObj(index -> BiomeId.parse("test:outer" + index)).toList();
    }

    private static List<Requirement> eitherOfEveryTwo(List<BiomeId> biomes) {
        List<Requirement> requirements = new ArrayList<>();
        for (int first = 0; first < biomes.size(); first++) {
            for (int second = first + 1; second < biomes.size(); second++) {
                requirements.add(new Requirement(List.of(biomes.get(first), biomes.get(second))));
            }
        }
        return requirements;
    }

    private static void allPairs(TinyGraphs builder, List<BiomeId> biomes) {
        for (int first = 0; first < biomes.size(); first++) {
            for (int second = first + 1; second < biomes.size(); second++) {
                builder.pair(biomes.get(first), biomes.get(second));
            }
        }
    }
}
