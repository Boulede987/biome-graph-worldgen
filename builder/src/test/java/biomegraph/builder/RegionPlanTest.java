package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class RegionPlanTest {

    private static final HexGraph CHAIN = HexGraph.of(BuilderFixtures.CHAIN);
    private static final HexGraph TRIO = HexGraph.of(BuilderFixtures.TRIO);
    private static final int PLAN_RADIUS = 8;
    private static final int CELLS = HexLattice.of(PLAN_RADIUS).cellCount();
    private static final int TRIO_CELLS = HexLattice.of(BuilderFixtures.TRIO_RADIUS).cellCount();
    private static final int CELLS_ABOVE_EVERY_MAXIMUM = 10_000;
    private static final double COPY_FILL = 0.8;
    // TRIO minima are 16 hexes: 0.95 of 91 hexes asks for a fourth copy that no longer fits.
    private static final double COPY_FILL_PAST_THE_LAST_FITTING_COPY = 0.95;
    private static final int CELLS_BELOW_THE_TRIO_MINIMA = 40;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void everyBiomeKeepsItsFirstRegion(long seed) {
        RegionPlan plan = RegionPlan.draw(CHAIN, CELLS, COPY_FILL, new SplittableRandom(seed));

        List<Integer> firstRegions = plan.biomeByRegion().subList(0, CHAIN.biomes().size());

        assertEquals(IntStream.range(0, CHAIN.biomes().size()).boxed().toList(), firstRegions);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void copiesStopOnceTheMinimaReachTheCopyFill(long seed) {
        RegionPlan plan = RegionPlan.draw(CHAIN, CELLS, COPY_FILL, new SplittableRandom(seed));

        long minima = minimaOf(CHAIN, plan, plan.regionCount());
        long minimaBeforeLastCopy = minimaOf(CHAIN, plan, plan.regionCount() - 1);

        assertTrue(plan.regionCount() > CHAIN.biomes().size(), "no copy drawn");
        assertTrue(minima >= COPY_FILL * CELLS, "minima " + minima);
        assertTrue(minimaBeforeLastCopy < COPY_FILL * CELLS, "one copy too many: " + minimaBeforeLastCopy);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void targetsStayWithinTheBiomeLimitsAndFillTheMap(long seed) {
        RegionPlan plan = RegionPlan.draw(CHAIN, CELLS, COPY_FILL, new SplittableRandom(seed));

        assertEquals(CELLS, plan.targetByRegion().stream().mapToInt(Integer::intValue).sum());
        for (int region = 0; region < plan.regionCount(); region++) {
            HexCountRange range = rangeOf(plan, region);
            int target = plan.targetByRegion().get(region);
            assertTrue(target >= range.min() && target <= range.max(), "region " + region + " target " + target + " outside " + range);
        }
    }

    @Test
    void copyFillZeroGivesOneRegionPerBiome() {
        RegionPlan plan = RegionPlan.draw(CHAIN, CELLS, 0, new SplittableRandom(1));

        assertEquals(CHAIN.biomes().size(), plan.regionCount());
    }

    @Test
    void aMapLargerThanEveryMaximumGetsEveryMaximum() {
        RegionPlan plan = RegionPlan.draw(CHAIN, CELLS_ABOVE_EVERY_MAXIMUM, 0, new SplittableRandom(1));

        for (int region = 0; region < plan.regionCount(); region++) {
            assertEquals(rangeOf(plan, region).max(), plan.targetByRegion().get(region));
        }
    }

    @Test
    void oneSeedGivesOnePlan() {
        RegionPlan first = RegionPlan.draw(CHAIN, CELLS, COPY_FILL, new SplittableRandom(9));
        RegionPlan second = RegionPlan.draw(CHAIN, CELLS, COPY_FILL, new SplittableRandom(9));

        assertEquals(first, second);
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 1.0, Double.NaN})
    void aCopyFillOutsideZeroToOneIsRejected(double copyFill) {
        assertThrows(IllegalArgumentException.class, () -> RegionPlan.draw(CHAIN, CELLS, copyFill, new SplittableRandom(1)));
        assertThrows(IllegalArgumentException.class, () -> new BuildSettings(1, 1, copyFill));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void copiesNeverPushTheMinimaPastTheCells(long seed) {
        RegionPlan plan = RegionPlan.draw(TRIO, TRIO_CELLS, COPY_FILL_PAST_THE_LAST_FITTING_COPY, new SplittableRandom(seed));

        long minima = minimaOf(TRIO, plan, plan.regionCount());

        assertTrue(minima <= TRIO_CELLS, "minima " + minima + " exceed " + TRIO_CELLS + " cells");
        assertEquals(TRIO_CELLS, plan.targetByRegion().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void aMapSmallerThanOneRegionPerBiomeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> RegionPlan.draw(TRIO, CELLS_BELOW_THE_TRIO_MINIMA, 0, new SplittableRandom(1)));
    }

    @Test
    void regionsPerBiomeCountsTheCopies() {
        RegionPlan plan = new RegionPlan(List.of(0, 1, 2, 0, 0), List.of(1, 1, 1, 1, 1));

        assertEquals(List.of(3, 1, 1), plan.regionsPerBiome(TRIO.biomes().size()));
    }

    @Test
    void mismatchedRegionListsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RegionPlan(List.of(0, 1), List.of(1)));
    }

    private static long minimaOf(HexGraph graph, RegionPlan plan, int regions) {
        long total = 0;
        for (int region = 0; region < regions; region++) {
            total += Math.max(1, rangeOf(graph, plan, region).min());
        }
        return total;
    }

    private static HexCountRange rangeOf(RegionPlan plan, int region) {
        return rangeOf(CHAIN, plan, region);
    }

    private static HexCountRange rangeOf(HexGraph graph, RegionPlan plan, int region) {
        return graph.hexCount(graph.biomes().get(plan.biomeByRegion().get(region)).id());
    }
}
