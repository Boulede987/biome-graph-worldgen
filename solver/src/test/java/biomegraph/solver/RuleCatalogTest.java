package biomegraph.solver;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.tier1.HexGraph;

class RuleCatalogTest {

    private static final Requirement LAND_NEEDS_SHORE = new Requirement(List.of(SHORE));

    /** SEA - SHORE - LAND, SEA on the border, LAND needs SHORE. */
    private static final BiomeGraph COAST = new TinyGraphs()
        .biome(SEA, 100, 900).biome(SHORE, 100, 500).biome(LAND, 100, 300, TinyGraphs.LOOSE, LAND_NEEDS_SHORE)
        .pair(SEA, SHORE).pair(SHORE, LAND).border(SEA).graph();

    @Test
    void everyRuleOfTheGraphHasOneSwitch() {
        List<RuleSwitch> expected = List.of(
            RuleSwitch.sizeRange(LAND), RuleSwitch.sizeRange(SEA), RuleSwitch.sizeRange(SHORE),
            RuleSwitch.forbiddenPair(LAND, SEA),
            RuleSwitch.requirement(LAND, LAND_NEEDS_SHORE),
            RuleSwitch.shape(LAND), RuleSwitch.shape(SEA), RuleSwitch.shape(SHORE),
            RuleSwitch.borderLegality(LAND), RuleSwitch.borderLegality(SHORE));

        List<RuleSwitch> rules = List.copyOf(RuleCatalog.of(HexGraph.of(COAST)).rules());

        assertEquals(expected, rules);
    }

    @Test
    void aForbiddenPairIsNamedTheSameWhicheverBiomeComesFirst() {
        assertEquals(RuleSwitch.forbiddenPair(LAND, SEA), RuleSwitch.forbiddenPair(SEA, LAND));
    }

    @Test
    void switchesReadAsTheRuleTheyRelax() {
        assertEquals("forbidden pair test:land / test:sea", RuleSwitch.forbiddenPair(SEA, LAND).toString());
        assertEquals("requirement test:land needs test:shore", RuleSwitch.requirement(LAND, LAND_NEEDS_SHORE).toString());
        assertEquals("border legality test:shore", RuleSwitch.borderLegality(SHORE).toString());
    }
    @Test
    void aGraphWithEveryPairAllowedAndEveryBiomeOnTheBorderHasOnlySizeAndShapeRules() {
        BiomeGraph open = new TinyGraphs().biome(SEA, 100, 900).biome(LAND, 100, 900).pair(SEA, LAND).border(SEA, LAND).graph();

        List<SwitchKind> kinds = RuleCatalog.of(HexGraph.of(open)).rules().stream().map(RuleSwitch::kind).distinct().toList();

        assertEquals(List.of(SwitchKind.SIZE_RANGE, SwitchKind.SHAPE), kinds);
    }

    @Test
    void aRequirementWithSeveralAlternativesListsThemInOrder() {
        Requirement shoreOrSea = new Requirement(List.of(SHORE, SEA));

        assertEquals("requirement test:land needs test:shore or test:sea", RuleSwitch.requirement(LAND, shoreOrSea).toString());
    }

    @Test
    void rulesSortByKindThenSubject() {
        List<RuleSwitch> shuffled = List.of(RuleSwitch.borderLegality(LAND), RuleSwitch.sizeRange(SHORE), RuleSwitch.shape(LAND), RuleSwitch.sizeRange(LAND));

        List<RuleSwitch> sorted = shuffled.stream().sorted().toList();

        assertEquals(List.of(RuleSwitch.sizeRange(LAND), RuleSwitch.sizeRange(SHORE), RuleSwitch.shape(LAND), RuleSwitch.borderLegality(LAND)), sorted);
    }
}
