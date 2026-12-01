package biomegraph.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.Perimeter;
import biomegraph.layout.ShapeLimits;

class PerimeterBoundsTest {

    private static final int CELLS = 30;
    private static final int MOST_COPIES = 6;
    private static final HexCountRange SIZES = new HexCountRange(3, 12);
    private static final int[] SMALLEST_REGIONS = {1, SIZES.min()};
    private static final HexCountRange LARGE_REGIONS = new HexCountRange(16, 25);
    private static final int LARGE_MAP_CELLS = 91;
    private static final CompactShape COMPACT = new CompactShape(1.5);
    private static final ElongatedShape ELONGATED = new ElongatedShape(1.5);
    private static final int ONE_REGION = 1;
    private static final int NO_SPLIT = Integer.MAX_VALUE;
    private static final int SLACK_PER_REGION = 2;
    private static final int CEILING_SLACK_PER_REGION = 3;
    private static final int SEVEN_HEX_COMPACT_LIMIT = 27;
    private static final int ONE_HEX_SIDES = 6;
    /** The ratio scales the rounding gap, and the elongated limit rounds once more. */
    private static final int STRETCHED_SLACK_PER_REGION = (int) Math.ceil(SLACK_PER_REGION * ELONGATED.minPerimeterRatio()) + 1;

    @Test
    void lowestNeverExceedsAnySplitsTotalMinimumPerimeter() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, CELLS);
        for (int smallest : SMALLEST_REGIONS) {
            forEachCopiesAndArea(smallest, (copies, area) -> {
                int best = extremeOverSplits(copies, area, smallest, Perimeter::minimum, Math::min, NO_SPLIT);
                assertWithinSlack(best, bounds.lowest(copies, area, smallest), copies, copies + " copies, " + area + " hexes, smallest " + smallest);
            });
        }
    }

    /** Regions of 16+ hexes break the exchange argument on the exact minimum; the concave bound must still hold. */
    @Test
    void lowestHoldsForLargeSmallestRegions() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, LARGE_REGIONS, LARGE_MAP_CELLS);
        int smallest = LARGE_REGIONS.min();
        for (int copies = 1; copies * smallest <= LARGE_MAP_CELLS; copies++) {
            for (int area = copies * smallest; area <= LARGE_MAP_CELLS; area++) {
                int best = extremeOverSplits(copies, area, smallest, Perimeter::minimum, Math::min, NO_SPLIT);
                assertWithinSlack(best, bounds.lowest(copies, area, smallest), copies, copies + " copies, " + area + " hexes");
            }
        }
    }

    @Test
    void stretchedLowestNeverExceedsAnySplitsElongatedTotal() {
        PerimeterBounds bounds = PerimeterBounds.of(ELONGATED, SIZES, CELLS);
        IntUnaryOperator stretched = cells -> ShapeLimits.smallestElongatedPerimeter(ELONGATED, cells);
        for (int smallest : SMALLEST_REGIONS) {
            forEachCopiesAndArea(smallest, (copies, area) -> {
                int best = extremeOverSplits(copies, area, smallest, stretched, Math::min, NO_SPLIT);
                assertWithinSlack(best, bounds.lowestStretched(copies, area, smallest), copies, STRETCHED_SLACK_PER_REGION, copies + " copies, " + area + " hexes, smallest " + smallest);
            });
        }
    }

    @Test
    void highestNeverFallsBelowAnySplitsCompactLimit() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, CELLS);
        IntUnaryOperator limit = cells -> Math.min(ShapeLimits.largestCompactPerimeter(COMPACT, cells), Perimeter.straightLine(cells));
        forEachCopiesAndArea(ONE_REGION, (copies, area) -> {
            int worst = extremeOverSplits(copies, area, ONE_REGION, limit, Math::max, 0);
            assertTrue(bounds.highest(copies, area) >= worst, copies + " copies, " + area + " hexes");
        });
    }

    /** Tight: the concave majorant lies at most a few edges above the true largest total. */
    @Test
    void highestStaysCloseToTheLargestCompactTotal() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, CELLS);
        IntUnaryOperator limit = cells -> Math.min(ShapeLimits.largestCompactPerimeter(COMPACT, cells), Perimeter.straightLine(cells));
        forEachCopiesAndArea(ONE_REGION, (copies, area) -> {
            int worst = extremeOverSplits(copies, area, ONE_REGION, limit, Math::max, 0);
            assertTrue(bounds.highest(copies, area) <= worst + CEILING_SLACK_PER_REGION * copies, copies + " copies, " + area + " hexes");
        });
    }

    /**
     * Pinned by hand for ratio 1.5: 7 hexes have a smallest outline of 18, so at most 27 (the hull may
     * pass a little above a point that is not one of its corners); one hex is capped by its 6 sides.
     */
    @Test
    void highestBracketsHandComputedLimits() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, CELLS);

        int sevenHexes = bounds.highest(1, 7);

        assertTrue(sevenHexes >= SEVEN_HEX_COMPACT_LIMIT && sevenHexes <= SEVEN_HEX_COMPACT_LIMIT + CEILING_SLACK_PER_REGION, "7 hexes: " + sevenHexes);
        assertEquals(ONE_HEX_SIDES, bounds.highest(1, 1));
    }

    @Test
    void aOneHexMapHasACeilingThroughItsOnlyPoint() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, 1);

        assertEquals(ONE_HEX_SIDES, bounds.highest(1, 1));
        assertEquals(1, bounds.compactCeiling().size());
    }

    @Test
    void impossibleSplitsAndUncheckedSizesAreRejected() {
        PerimeterBounds bounds = PerimeterBounds.of(COMPACT, SIZES, CELLS);

        assertThrows(IllegalArgumentException.class, () -> bounds.lowest(0, 5, ONE_REGION), "no regions");
        assertThrows(IllegalArgumentException.class, () -> bounds.lowest(1, CELLS + 1, ONE_REGION), "more hexes than the map");
        assertThrows(IllegalArgumentException.class, () -> bounds.lowest(4, 10, SIZES.min()), "4 regions of 3+ hexes cannot hold 10");
        assertThrows(IllegalArgumentException.class, () -> bounds.lowest(1, 5, 2), "smallest size neither 1 nor the size minimum");
        assertThrows(IllegalStateException.class, () -> bounds.lowestStretched(1, 5, ONE_REGION), "compact shape has no stretched bound");
    }

    @Test
    void anElongatedBiomeHasNoCompactCeilingBeyondAStraightLine() {
        PerimeterBounds bounds = PerimeterBounds.of(ELONGATED, SIZES, CELLS);

        int copies = 3;
        int area = 10;
        int straightLines = 4 * area + 2 * copies;

        assertEquals(straightLines, bounds.highest(copies, area));
    }

    private static void assertWithinSlack(int trueMinimum, int bound, int copies, String context) {
        assertWithinSlack(trueMinimum, bound, copies, SLACK_PER_REGION, context);
    }

    /** Sound: never above the true minimum. Useful: at most the rounding of each square root below it, per region. */
    private static void assertWithinSlack(int trueMinimum, int bound, int copies, int slackPerRegion, String context) {
        assertTrue(bound <= trueMinimum, context + ": bound " + bound + " above the true minimum " + trueMinimum);
        assertTrue(bound >= trueMinimum - slackPerRegion * copies, context + ": bound " + bound + " too loose for " + trueMinimum);
    }

    private interface CopiesAndArea {
        void accept(int copies, int area);
    }

    private interface Combine {
        int apply(int first, int second);
    }

    private static void forEachCopiesAndArea(int smallest, CopiesAndArea action) {
        for (int copies = 1; copies <= MOST_COPIES; copies++) {
            for (int area = copies * smallest; area <= CELLS; area++) {
                action.accept(copies, area);
            }
        }
    }

    /** Best total over every split of the area into the copies, each region at least the smallest size. */
    private static int extremeOverSplits(int copies, int area, int smallest, IntUnaryOperator perRegion, Combine combine, int start) {
        if (copies == 1) {
            return perRegion.applyAsInt(area);
        }
        int best = start;
        for (int first = smallest; area - first >= (copies - 1) * smallest; first++) {
            best = combine.apply(best, perRegion.applyAsInt(first) + extremeOverSplits(copies - 1, area - first, smallest, perRegion, combine, start));
        }
        return best;
    }
}
