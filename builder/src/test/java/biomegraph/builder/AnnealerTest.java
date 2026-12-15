package biomegraph.builder;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static biomegraph.builder.BuilderFixtures.NO_WORLD;
import static biomegraph.builder.BuilderFixtures.NO_WORLD_RADIUS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class AnnealerTest {

    private static final int RADIUS = 5;
    private static final long ANY_SEED = 11;
    private static final BooleanSupplier NEVER = () -> false;
    private static final BooleanSupplier AT_ONCE = () -> true;
    private static final double START_TEMPERATURE = 3.0;
    private static final long SHORT_COOLING_PER_HEX = 50;
    private static final long SHORT_REHEAT_PER_HEX = 20;
    private static final int REHEATS = 5;
    private static final List<Double> REHEAT_TEMPERATURES = List.of(1.0);
    /** So hot, over so few moves, that a reheat almost always ends worse than where it started. */
    private static final double SCORCHING = 50.0;
    private static final long ONE_MOVE_PER_HEX = 1;
    private static final BuildSettings SHORT_RUN = new BuildSettings(SHORT_COOLING_PER_HEX, START_TEMPERATURE, SHORT_REHEAT_PER_HEX, REHEAT_TEMPERATURES, REHEATS);
    private static final int CHECKS_BEFORE_STOP = 5;

    @Test
    void aStopRequestedAtOnceMakesNoMove() {
        RegionMap map = openMap(CHAIN, RADIUS);
        long startCost = map.cost();
        assertTrue(startCost > 0, "the open map is already valid, so stopping proves nothing");

        long moves = new Annealer(map.hexCount()).run(map, new SplittableRandom(ANY_SEED), SHORT_RUN, AT_ONCE);

        assertEquals(0, moves);
        assertEquals(startCost, map.cost());
    }

    @Test
    void theSearchStopsAtZeroCostBeforeItsBudget() {
        RegionMap map = openMap(CHAIN, RADIUS);
        assertTrue(map.cost() > 0, "the open map is already valid");
        long coolingBudget = BuilderFixtures.SMALL_MAP.coolingMovesPerHex() * map.hexCount();

        long moves = new Annealer(map.hexCount()).run(map, new SplittableRandom(ANY_SEED), BuilderFixtures.SMALL_MAP, NEVER);

        assertEquals(0, map.cost());
        assertTrue(moves < coolingBudget, moves + " moves, cooling budget " + coolingBudget);
    }

    @Test
    void aSpentBudgetCountsEveryMoveAndKeepsTheBestMap() {
        RegionMap map = openMap(NO_WORLD, NO_WORLD_RADIUS);
        long budget = (SHORT_COOLING_PER_HEX + REHEATS * SHORT_REHEAT_PER_HEX) * map.hexCount();

        long moves = new Annealer(map.hexCount()).run(map, new SplittableRandom(ANY_SEED), SHORT_RUN, NEVER);

        assertEquals(budget, moves);
        assertTrue(map.cost() > 0);
        Counters.assertMatchRecount(map, "after a spent budget");
    }

    @Test
    void aStopMidRunLeavesAConsistentMap() {
        RegionMap map = openMap(NO_WORLD, NO_WORLD_RADIUS);
        AtomicInteger checks = new AtomicInteger();

        long moves = new Annealer(map.hexCount()).run(map, new SplittableRandom(ANY_SEED), SHORT_RUN, () -> checks.incrementAndGet() > CHECKS_BEFORE_STOP);

        assertTrue(moves > 0 && moves < (SHORT_COOLING_PER_HEX + REHEATS * SHORT_REHEAT_PER_HEX) * map.hexCount(), moves + " moves");
        Counters.assertMatchRecount(map, "after a stop");
    }

    @Test
    void reheatsThatEndWorseAreUndone() {
        BuildSettings coolingOnly = new BuildSettings(SHORT_COOLING_PER_HEX, START_TEMPERATURE, ONE_MOVE_PER_HEX, List.of(SCORCHING), 0);
        BuildSettings withWorseReheats = new BuildSettings(SHORT_COOLING_PER_HEX, START_TEMPERATURE, ONE_MOVE_PER_HEX, List.of(SCORCHING), REHEATS);
        RegionMap cooled = openMap(NO_WORLD, NO_WORLD_RADIUS);
        new Annealer(cooled.hexCount()).run(cooled, new SplittableRandom(ANY_SEED), coolingOnly, NEVER);
        RegionMap reheated = openMap(NO_WORLD, NO_WORLD_RADIUS);

        new Annealer(reheated.hexCount()).run(reheated, new SplittableRandom(ANY_SEED), withWorseReheats, NEVER);

        assertTrue(reheated.cost() <= cooled.cost(), "reheated " + reheated.cost() + ", cooled only " + cooled.cost());
        Counters.assertMatchRecount(reheated, "after reheats");
    }

    @Test
    void aMapOfAnotherSizeIsRejected() {
        RegionMap map = openMap(CHAIN, RADIUS);

        assertThrows(IllegalArgumentException.class, () -> new Annealer(map.hexCount() + 1).run(map, new SplittableRandom(ANY_SEED), SHORT_RUN, NEVER));
    }

    private static RegionMap openMap(BiomeGraph graph, int radius) {
        return RegionMap.open(HexGraph.of(graph), HexLattice.of(radius), new SplittableRandom(ANY_SEED));
    }
}
