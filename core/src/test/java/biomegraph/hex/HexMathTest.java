package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import biomegraph.graph.WidthRange;

class HexMathTest {

    @ParameterizedTest
    @CsvSource({"300, 700, 9, 49", "500, 800, 25, 64", "650, 1000, 43, 100", "650, 1500, 43, 225", "100, 100, 1, 1"})
    void widthRangeConvertsToTheSquareOfHexWidths(int minBlocks, int maxBlocks, int minHexes, int maxHexes) {
        assertEquals(new HexCountRange(minHexes, maxHexes), HexUnits.hexCount(new WidthRange(minBlocks, maxBlocks)));
    }

    @Test
    void aRangeBetweenTwoWholeCountsIsEmpty() {
        HexCountRange range = HexUnits.hexCount(new WidthRange(110, 140));

        assertAll(
            () -> assertEquals(new HexCountRange(2, 1), range),
            () -> assertTrue(range.isEmpty()),
            () -> assertFalse(new HexCountRange(1, 1).isEmpty())
        );
    }

    @ParameterizedTest
    @CsvSource({"86, 0", "87, 1", "200, 2", "433, 4", "434, 5"})
    void maxWidthCountsHexesAcrossFlats(int blocks, int hexes) {
        assertEquals(hexes, HexUnits.maxWidthHexes(blocks));
    }

    @ParameterizedTest
    @CsvSource({"0, 1, 0", "3, 37, 18", "10, 331, 60", "23, 1657, 138", "30, 2791, 180"})
    void hexagonCellAndBorderCounts(int radius, int cells, int borderRing) {
        assertAll(
            () -> assertEquals(cells, HexagonMap.cellCount(radius)),
            () -> assertEquals(borderRing, HexagonMap.borderRingSize(radius))
        );
    }

    @ParameterizedTest
    @CsvSource({"3, 1, 37", "3, 2, 19", "3, 4, 1", "3, 5, 0", "30, 3, 2437"})
    void cellsAtDistanceAtLeastShrinkTheHexagonByOneRingPerStep(int radius, int distance, int cells) {
        assertEquals(cells, HexagonMap.cellsAtDistanceAtLeast(radius, distance));
    }

    @ParameterizedTest
    @CsvSource({"1, 6, 6", "2, 10, 10", "7, 18, 30", "19, 30, 78", "37, 42, 150"})
    void perimeterBounds(int cells, int minimum, int straightLine) {
        assertAll(
            () -> assertEquals(minimum, Perimeter.minimum(cells)),
            () -> assertEquals(straightLine, Perimeter.straightLine(cells))
        );
    }
}
