package biomegraph.layout;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class LayoutValidatorTest {

    private static final int RADIUS = 1;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    /** Rim cells of the radius-1 hexagon in walking order, as (column, row). */
    private static final int[][] RING = {{0, -1}, {1, -1}, {1, 0}, {0, 1}, {-1, 1}, {-1, 0}};

    /** Six rim cells of SEA around a LAND centre. */
    private static final BiomeGraph ISLAND = new TinyGraphs()
        .biome(SEA, 200, 300).biome(LAND, 100, 100)
        .pair(SEA, LAND).border(SEA).graph();

    @Test
    void aCleanLayoutHasNoViolations() {
        assertEquals(List.of(), violations(ISLAND, island(LAND)));
    }

    @Test
    void anAbsentBiomeBreaksPresence() {
        assertRules(ISLAND, island(SEA), Set.of(RuleKind.PRESENCE));
    }

    @Test
    void aRegionAboveItsMaximumBreaksItsSize() {
        BiomeGraph smallSea = new TinyGraphs().biome(SEA, 100, 200).biome(LAND, 100, 100).pair(SEA, LAND).border(SEA).graph();

        assertRules(smallSea, island(LAND), Set.of(RuleKind.SIZE));
    }

    @Test
    void separatePatchesOfOneBiomeAreSeparateRegions() {
        // At most 1 hex per region: three one-hex patches pass, one three-hex region would not.
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 100).biome(SHORE, 100, 100).biome(LAND, 100, 100)
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();

        assertEquals(List.of(), violations(graph, layout(LAND, SEA, SHORE, SEA, SHORE, SEA, SHORE)));
    }

    @Test
    void everyRegionIsCheckedForItsSize() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 200, 300).biome(SHORE, 100, 300).biome(LAND, 100, 100)
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();
        List<BiomeId> cells = layout(LAND, SEA, SHORE, SEA, SHORE, SEA, SHORE);

        long seaSizeViolations = ruleList(graph, cells, SEA).stream().filter(RuleKind.SIZE::equals).count();

        assertEquals(3, seaSizeViolations, () -> violations(graph, cells).toString());
    }

    @Test
    void everyRegionIsCheckedForItsRequirements() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 300, TinyGraphs.LOOSE, new Requirement(List.of(SHORE))).biome(SHORE, 100, 300).biome(HILLS, 100, 300).biome(LAND, 100, 100)
            .pair(SEA, SHORE).pair(SEA, HILLS).pair(SEA, LAND).pair(SHORE, HILLS).pair(SHORE, LAND).pair(HILLS, LAND)
            .border(SEA, SHORE, HILLS).graph();
        List<BiomeId> cells = layout(LAND, SEA, SHORE, SEA, HILLS, SEA, HILLS);

        assertEquals(List.of(RuleKind.REQUIREMENT), ruleList(graph, cells, SEA), () -> violations(graph, cells).toString());
    }

    @Test
    void touchingBiomesWithoutAnAllowedPairBreakAdjacency() {
        BiomeGraph noPair = new TinyGraphs().biome(SEA, 200, 300).biome(LAND, 100, 100).border(SEA).graph();

        assertRules(noPair, island(LAND), Set.of(RuleKind.ADJACENCY));
    }

    @Test
    void aRimCellOfANonBorderBiomeBreaksTheBorder() {
        List<BiomeId> cells = layout(SEA, LAND, SEA, SEA, SEA, SEA, SEA);

        assertTrue(rules(ISLAND, cells).contains(RuleKind.BORDER), () -> violations(ISLAND, cells).toString());
    }

    @Test
    void aMissingRequiredContactBreaksTheRequirement() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 200, 300, TinyGraphs.LOOSE, new Requirement(List.of(SHORE))).biome(LAND, 100, 100).biome(SHORE, 100, 100)
            .pair(SEA, LAND).pair(SEA, SHORE).border(SEA, SHORE).graph();

        assertTrue(rules(graph, island(LAND)).contains(RuleKind.REQUIREMENT), () -> violations(graph, island(LAND)).toString());
    }

    @Test
    void touchingTheOutsideMeetsABorderRequirement() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 200, 300, TinyGraphs.LOOSE, new Requirement(List.of(BiomeGraph.BORDER))).biome(LAND, 100, 100)
            .pair(SEA, LAND).border(SEA).graph();

        assertEquals(List.of(), violations(graph, island(LAND)));
    }

    @Test
    void aRingIsTooLongForATightCompactShape() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 200, 300, new CompactShape(1.0)).biome(LAND, 100, 100)
            .pair(SEA, LAND).border(SEA).graph();

        assertRules(graph, island(LAND), Set.of(RuleKind.SHAPE));
    }

    @Test
    void aCompactCellWithOneSameBiomeNeighbourBreaksTheShape() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 100, 300).biome(SHORE, 173, 300, new CompactShape(10.0)).biome(LAND, 100, 100)
            .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE).graph();

        assertRules(graph, layout(LAND, SHORE, SHORE, SHORE, SEA, SEA, SEA), Set.of(RuleKind.SHAPE));
    }

    @Test
    void aBlobIsTooShortForAnElongatedShape() {
        BiomeGraph graph = new TinyGraphs()
            .biome(SEA, 200, 300, new ElongatedShape(3.0)).biome(LAND, 100, 100)
            .pair(SEA, LAND).border(SEA).graph();

        assertRules(graph, island(LAND), Set.of(RuleKind.SHAPE));
    }

    @Test
    void aBiomeDeletedFromTheGraphIsReportedWithItsHexCount() {
        List<LayoutViolation> found = violations(ISLAND, layout(SHORE, SEA, SEA, SHORE, SEA, SEA, SEA));

        assertEquals(List.of(new LayoutViolation(RuleKind.DELETED_BIOME, SHORE, "is not in the graph (2 hexes)")), found);
    }

    /** Shore comes first in the cells, hills first by id. */
    @Test
    void deletedBiomesAreReportedInIdOrder() {
        List<LayoutViolation> found = violations(ISLAND, layout(SHORE, SEA, SEA, SHORE, HILLS, SEA, SEA));

        assertEquals(List.of(new LayoutViolation(RuleKind.DELETED_BIOME, HILLS, "is not in the graph (1 hexes)"),
            new LayoutViolation(RuleKind.DELETED_BIOME, SHORE, "is not in the graph (2 hexes)")), found);
    }

    @Test
    void aLayoutOfTheWrongSizeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> LayoutValidator.violations(HexGraph.of(ISLAND), new WorldLayout(RADIUS + 1, island(LAND))));
    }

    private static List<BiomeId> island(BiomeId centre) {
        return layout(centre, SEA, SEA, SEA, SEA, SEA, SEA);
    }

    /** The centre biome, then the six rim biomes in walking order. */
    private static List<BiomeId> layout(BiomeId centre, BiomeId... rim) {
        BiomeId[] cells = new BiomeId[LATTICE.cellCount()];
        cells[LATTICE.cellAt(0, 0)] = centre;
        for (int step = 0; step < RING.length; step++) {
            cells[LATTICE.cellAt(RING[step][0], RING[step][1])] = rim[step];
        }
        return Arrays.asList(cells);
    }

    private static List<LayoutViolation> violations(BiomeGraph graph, List<BiomeId> cells) {
        return LayoutValidator.violations(HexGraph.of(graph), new WorldLayout(RADIUS, cells));
    }

    private static List<RuleKind> ruleList(BiomeGraph graph, List<BiomeId> cells, BiomeId biome) {
        return violations(graph, cells).stream().filter(violation -> violation.biome().equals(biome)).map(LayoutViolation::rule).toList();
    }

    private static Set<RuleKind> rules(BiomeGraph graph, List<BiomeId> cells) {
        return violations(graph, cells).stream().map(LayoutViolation::rule).collect(Collectors.toSet());
    }

    private static void assertRules(BiomeGraph graph, List<BiomeId> cells, Set<RuleKind> expected) {
        assertEquals(expected, rules(graph, cells), () -> violations(graph, cells).toString());
    }
}
