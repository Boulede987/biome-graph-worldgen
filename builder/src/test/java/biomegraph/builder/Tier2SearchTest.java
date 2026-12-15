package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.NO_WORLD;
import static biomegraph.builder.BuilderFixtures.NO_WORLD_RADIUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.RuleKind;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.graph.TinyGraphs;
import biomegraph.tier1.HexGraph;

class Tier2SearchTest {

    private static final int RADIUS = 5;
    private static final double GENEROUS_WALL_SECONDS = 120;
    /** Long enough for many quick seeds to finish on a loaded machine; the no-world search always runs to the cap. */
    private static final double SHORT_WALL_SECONDS = 2;
    /** Far shorter than one seed of the editor budget, so every seed is cut off. */
    private static final double CUT_OFF_WALL_SECONDS = 0.5;
    private static final int MOST_THREADS = 6;
    private static final long QUICK_MOVES_PER_HEX = 100;
    private static final double QUICK_START_TEMPERATURE = 3.0;
    private static final int QUICK_REHEATS = 1;
    /** Small enough that many seeds finish within the short cap. */
    private static final BuildSettings QUICK_BUILD = new BuildSettings(QUICK_MOVES_PER_HEX, QUICK_START_TEMPERATURE, QUICK_MOVES_PER_HEX,
        List.of(1.0), QUICK_REHEATS);
    private static final int START_BIOMES = 4;
    private static final long START_SEED = 1;
    private static final int STARTS = 3;

    @Test
    void theWitnessIsTheLowestSeedThatBuildsForAnyThreadCount() {
        HexGraph graph = HexGraph.of(CHAIN);

        Witness alone = assertInstanceOf(Witness.class, search(graph, 1, GENEROUS_WALL_SECONDS, BuilderFixtures.SMALL_MAP));
        Witness parallel = assertInstanceOf(Witness.class, search(graph, MOST_THREADS, GENEROUS_WALL_SECONDS, BuilderFixtures.SMALL_MAP));

        assertEquals(lowestBuildingSeed(graph), alone.seed());
        assertEquals(alone.seed(), parallel.seed());
        assertEquals(LayoutHash.of(alone.layout()), LayoutHash.of(parallel.layout()));
    }

    @Test
    void aGraphWithNoWorldReturnsNoWitness() {
        assertInstanceOf(NoWitness.class, search(HexGraph.of(NO_WORLD), MOST_THREADS, SHORT_WALL_SECONDS, QUICK_BUILD));
    }

    @Test
    void aGraphWithNoWorldNamesTheBrokenRulesOfItsClosestSeed() {
        NoWitness none = assertInstanceOf(NoWitness.class, search(HexGraph.of(NO_WORLD), MOST_THREADS, SHORT_WALL_SECONDS, QUICK_BUILD));

        assertTrue(none.seedsTried() > 0, "no seed finished within the cap");
        assertTrue(none.closestViolations().stream().map(LayoutViolation::rule).anyMatch(rule -> rule == RuleKind.SIZE || rule == RuleKind.ADJACENCY),
            none.closestViolations().toString());
    }

    @Test
    void seedsCutOffByTheCapStillNameBrokenRules() {
        NoWitness none = assertInstanceOf(NoWitness.class,
            search(HexGraph.of(NO_WORLD), MOST_THREADS, CUT_OFF_WALL_SECONDS, BuildSettings.EDITOR_CHECK));

        assertEquals(0, none.seedsTried(), "a seed finished, so this does not test the cut-off path");
        assertFalse(none.closestViolations().isEmpty());
    }

    @Test
    void repairingAValidWorldReturnsItAsSeedZero() {
        WorldLayout world = RandomLayouts.grow(RADIUS, START_BIOMES, START_SEED);
        SearchSettings settings = new SearchSettings(MOST_THREADS, GENEROUS_WALL_SECONDS, BuildSettings.EDIT_REPAIR);

        Witness witness = assertInstanceOf(Witness.class, new Tier2Search().repair(HexGraph.of(WitnessGraphs.exact(world)), List.of(world), settings));

        assertEquals(0, witness.seed());
        assertEquals(world, witness.layout());
    }

    @Test
    void aRepairThatFailsNamesTheBrokenRules() {
        WorldLayout allSea = new WorldLayout(NO_WORLD_RADIUS, Collections.nCopies(HexLattice.of(NO_WORLD_RADIUS).cellCount(), TinyGraphs.SEA));
        SearchSettings settings = new SearchSettings(MOST_THREADS, SHORT_WALL_SECONDS, QUICK_BUILD);

        NoWitness none = assertInstanceOf(NoWitness.class, new Tier2Search().repair(HexGraph.of(NO_WORLD), List.of(allSea), settings));

        assertFalse(none.closestViolations().isEmpty());
    }

    @Test
    void repairSeedsCycleThroughTheStartWorlds() {
        assertEquals(List.of(0, 1, 2, 0, 1), List.of(0L, 1L, 2L, 3L, 4L).stream().map(seed -> Tier2Search.startIndex(STARTS, seed)).toList());
    }

    @Test
    void aRepairWithNoStartWorldIsRejected() {
        SearchSettings settings = new SearchSettings(MOST_THREADS, SHORT_WALL_SECONDS, QUICK_BUILD);

        assertThrows(IllegalArgumentException.class, () -> new Tier2Search().repair(HexGraph.of(CHAIN), List.of(), settings));
    }

    private static Tier2Outcome search(HexGraph graph, int threads, double wallSeconds, BuildSettings buildSettings) {
        return new Tier2Search().search(graph, RADIUS, new SearchSettings(threads, wallSeconds, buildSettings));
    }

    private static long lowestBuildingSeed(HexGraph graph) {
        long seed = 0;
        while (!(new WorldBuilder().build(graph, HexLattice.of(RADIUS), seed, BuilderFixtures.SMALL_MAP) instanceof Built)) {
            seed++;
        }
        return seed;
    }
}
