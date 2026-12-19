package biomegraph.layout;

import static biomegraph.layout.SmallWorlds.FIRST;
import static biomegraph.layout.SmallWorlds.SECOND;
import static biomegraph.layout.SmallWorlds.THIRD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LayoutDistanceTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final long OTHER_SEED = 9;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final WorldLayout OTHER = RandomLayouts.grow(RADIUS, BIOMES, OTHER_SEED);
    private static final double FULL_PERCENT = 100.0;
    private static final double TOLERANCE = 1e-9;
    private static final int SMALL_CELLS = SmallWorlds.LATTICE.cellCount();
    /** A third centre ringed by first: its only touching pair is first-third. */
    private static final WorldLayout RINGED = SmallWorlds.of(THIRD, SmallWorlds.ringOf(FIRST));

    @Test
    void aWorldIsFullyAlikeItself() {
        LayoutDistance distance = LayoutDistance.between(WORLD, WORLD);

        assertEquals(FULL_PERCENT, distance.sharedPairsPercent(), TOLERANCE);
        assertEquals(FULL_PERCENT, distance.samePlacePercent(), TOLERANCE);
    }

    /** One turn, one mirror, and their inverses: only a search over orientations matches these. */
    @ParameterizedTest
    @ValueSource(ints = {1, 5, 6, 11})
    void aTurnedWorldIsFullyAlikeItsOriginal(int orientation) {
        LayoutDistance distance = LayoutDistance.between(WORLD, TurnedLayouts.turned(WORLD, orientation));

        assertEquals(FULL_PERCENT, distance.samePlacePercent(), TOLERANCE);
        assertEquals(FULL_PERCENT, distance.sharedPairsPercent(), TOLERANCE);
    }

    @Test
    void sharesAreCountedExactlyOnAHandDrawnPair() {
        WorldLayout half = SmallWorlds.of(THIRD, FIRST, FIRST, FIRST, SECOND, SECOND, SECOND);

        LayoutDistance distance = LayoutDistance.between(RINGED, half);

        double oneOfThreePairs = FULL_PERCENT / 3;
        double centreAndThreeRingHexes = FULL_PERCENT * 4 / SMALL_CELLS;
        assertEquals(oneOfThreePairs, distance.sharedPairsPercent(), TOLERANCE);
        assertEquals(centreAndThreeRingHexes, distance.samePlacePercent(), TOLERANCE);
    }

    @Test
    void differentWorldsAreLessAlike() {
        LayoutDistance distance = LayoutDistance.between(WORLD, OTHER);

        assertTrue(distance.sharedPairsPercent() < FULL_PERCENT, distance.toString());
        assertTrue(distance.samePlacePercent() < FULL_PERCENT, distance.toString());
    }

    @Test
    void theDistanceIsTheSameBothWays() {
        LayoutDistance forward = LayoutDistance.between(WORLD, OTHER);
        LayoutDistance backward = LayoutDistance.between(OTHER, WORLD);

        assertEquals(forward, backward);
    }

    @Test
    void theClosestTakesEachShareFromWhicheverWorldIsHighestOnIt() {
        WorldLayout samePairsNoPlace = SmallWorlds.of(FIRST, SmallWorlds.ringOf(THIRD));
        WorldLayout noPairsSameRing = SmallWorlds.of(SECOND, SmallWorlds.ringOf(FIRST));

        LayoutDistance closest = LayoutDistance.closest(RINGED, List.of(samePairsNoPlace, noPairsSameRing));

        assertEquals(FULL_PERCENT, closest.sharedPairsPercent(), TOLERANCE);
        assertEquals(FULL_PERCENT * (SMALL_CELLS - 1) / SMALL_CELLS, closest.samePlacePercent(), TOLERANCE);
    }

    @Test
    void worldsWithNoTouchingPairCountAsSharingAllPairs() {
        WorldLayout allFirst = SmallWorlds.of(FIRST, SmallWorlds.ringOf(FIRST));
        WorldLayout allSecond = SmallWorlds.of(SECOND, SmallWorlds.ringOf(SECOND));

        LayoutDistance distance = LayoutDistance.between(allFirst, allSecond);

        assertEquals(FULL_PERCENT, distance.sharedPairsPercent(), TOLERANCE);
        assertEquals(0, distance.samePlacePercent(), TOLERANCE);
    }

    @Test
    void worldsOfDifferentRadiiAreRejected() {
        WorldLayout smaller = RandomLayouts.grow(RADIUS - 1, BIOMES, WORLD_SEED);

        IllegalArgumentException between = assertThrows(IllegalArgumentException.class, () -> LayoutDistance.between(WORLD, smaller));
        assertThrows(IllegalArgumentException.class, () -> LayoutDistance.closest(WORLD, List.of(smaller)));

        assertTrue(between.getMessage().contains(RADIUS + " and " + (RADIUS - 1)), between.getMessage());
    }

    @Test
    void anEmptyLibraryIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutDistance.closest(WORLD, List.of()));

        assertTrue(error.getMessage().contains("empty library"), error.getMessage());
    }
}
