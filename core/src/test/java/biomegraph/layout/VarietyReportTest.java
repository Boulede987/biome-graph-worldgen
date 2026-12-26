package biomegraph.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class VarietyReportTest {

    private static final double TOLERANCE = 1e-9;
    /** (shared pairs, same place) */
    private static final LayoutDistance LOW = new LayoutDistance(40, 10);
    private static final LayoutDistance MIDDLE = new LayoutDistance(50, 20);
    private static final LayoutDistance HIGH = new LayoutDistance(60, 30);
    private static final int RADIUS = 6;
    private static final int BIOMES = 5;
    private static final long FIRST_SEED = 1;
    private static final long SECOND_SEED = 2;
    private static final long THIRD_SEED = 3;
    private static final WorldLayout FIRST = RandomLayouts.grow(RADIUS, BIOMES, FIRST_SEED);
    private static final WorldLayout SECOND = RandomLayouts.grow(RADIUS, BIOMES, SECOND_SEED);
    private static final WorldLayout THIRD = RandomLayouts.grow(RADIUS, BIOMES, THIRD_SEED);

    @Test
    void theMedianOfAnOddCountIsTheMiddleValue() {
        double median = VarietyReport.median(List.of(HIGH, LOW, MIDDLE), LayoutDistance::sharedPairsPercent);

        assertEquals(MIDDLE.sharedPairsPercent(), median, TOLERANCE);
    }

    @Test
    void theMedianOfAnEvenCountIsTheMeanOfTheTwoMiddleValues() {
        double median = VarietyReport.median(List.of(LOW, MIDDLE), LayoutDistance::samePlacePercent);

        assertEquals((LOW.samePlacePercent() + MIDDLE.samePlacePercent()) / 2, median, TOLERANCE);
    }

    @Test
    void theMedianOfNothingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> VarietyReport.median(List.of(), LayoutDistance::samePlacePercent));
    }

    @Test
    void aShareThatIsNotANumberIsRejected() {
        LayoutDistance broken = new LayoutDistance(Double.NaN, 0);

        assertThrows(IllegalArgumentException.class, () -> VarietyReport.highest(List.of(broken), LayoutDistance::sharedPairsPercent));
    }

    @Test
    void generatedWorldsNoMoreAlikeThanTheLibraryAreWithinRange() {
        VarietyReport report = new VarietyReport(List.of(MIDDLE, HIGH), List.of(LOW, MIDDLE, HIGH), List.of());

        assertTrue(report.medianWithinLibraryRange());
    }

    @Test
    void aMedianEqualToTheLibrarysHighestIsWithinRange() {
        VarietyReport report = new VarietyReport(List.of(LOW, MIDDLE), List.of(MIDDLE), List.of());

        assertTrue(report.medianWithinLibraryRange());
    }

    @Test
    void generatedWorldsMoreAlikeInPlaceAreOutOfRange() {
        LayoutDistance alikeInPlace = new LayoutDistance(LOW.sharedPairsPercent(), HIGH.samePlacePercent());
        VarietyReport report = new VarietyReport(List.of(LOW, MIDDLE), List.of(alikeInPlace), List.of());

        assertFalse(report.medianWithinLibraryRange());
    }

    @Test
    void generatedWorldsMoreAlikeInPairsAreOutOfRange() {
        LayoutDistance alikeInPairs = new LayoutDistance(HIGH.sharedPairsPercent(), LOW.samePlacePercent());
        VarietyReport report = new VarietyReport(List.of(LOW, MIDDLE), List.of(alikeInPairs), List.of());

        assertFalse(report.medianWithinLibraryRange());
    }

    @Test
    void aReportWithNoGeneratedWorldCannotJudge() {
        VarietyReport report = VarietyReport.of(List.of(FIRST, SECOND), List.of());

        assertThrows(IllegalStateException.class, report::medianWithinLibraryRange);
    }

    @Test
    void aReportWithNoLibraryPairIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new VarietyReport(List.of(), List.of(LOW), List.of()));
    }

    @Test
    void aLibraryOfOneWorldHasNoRangeOfItsOwn() {
        assertThrows(IllegalArgumentException.class, () -> VarietyReport.of(List.of(FIRST), List.of(SECOND)));
    }

    @Test
    void aLibraryOfTwoWorldsIsEnough() {
        VarietyReport report = VarietyReport.of(List.of(FIRST, SECOND), List.of(THIRD));

        assertEquals(List.of(LayoutDistance.between(FIRST, SECOND)), report.library());
    }

    @Test
    void eachGeneratedWorldIsMeasuredAgainstTheLibraryAndAgainstTheOthers() {
        VarietyReport report = VarietyReport.of(List.of(FIRST, SECOND), List.of(FIRST, THIRD));

        assertEquals(List.of(LayoutDistance.closest(FIRST, List.of(FIRST, SECOND)), LayoutDistance.closest(THIRD, List.of(FIRST, SECOND))),
            report.toClosestLibrary());
        assertEquals(List.of(LayoutDistance.between(FIRST, THIRD)), report.betweenGenerated());
    }
}
