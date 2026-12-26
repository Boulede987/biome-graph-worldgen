package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HexLatticeTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 30})
    void cellCountMatchesTheHexagonFormula(int radius) {
        assertEquals(HexagonMap.cellCount(radius), HexLattice.of(radius).cellCount());
    }

    @Test
    void distanceCountsHexStepsBetweenCells() {
        HexLattice lattice = HexLattice.of(3);
        int centre = lattice.cellAt(0, 0);

        assertAll(
            () -> assertEquals(0, lattice.distance(centre, centre)),
            () -> assertEquals(1, lattice.distance(centre, lattice.cellAt(1, -1))),
            () -> assertEquals(3, lattice.distance(centre, lattice.cellAt(-3, 3))),
            () -> assertEquals(6, lattice.distance(lattice.cellAt(3, 0), lattice.cellAt(-3, 0))),
            () -> assertEquals(5, lattice.distance(lattice.cellAt(2, 1), lattice.cellAt(-3, 1))));
    }

    @Test
    void everyNeighbourOrOutsideEdgeAddsUpToSix() {
        HexLattice lattice = HexLattice.of(3);

        IntStream.range(0, lattice.cellCount()).forEach(cell ->
            assertEquals(6, lattice.neighbours(cell).length + lattice.outsideEdgeCount(cell), "cell " + cell));
    }

    @Test
    void outsideEdgesAreThreeAtCornersTwoOnSidesZeroInside() {
        HexLattice lattice = HexLattice.of(3);
        int[] outsideEdges = IntStream.range(0, lattice.cellCount()).map(lattice::outsideEdgeCount).toArray();

        assertAll(
            () -> assertEquals(6, Arrays.stream(outsideEdges).filter(count -> count == 3).count()),
            () -> assertEquals(12, Arrays.stream(outsideEdges).filter(count -> count == 2).count()),
            () -> assertEquals(19, Arrays.stream(outsideEdges).filter(count -> count == 0).count())
        );
    }

    @Test
    void distanceFromOutsideIsOneOnTheRimAndRadiusPlusOneAtTheCentre() {
        HexLattice lattice = HexLattice.of(3);
        int[] distances = IntStream.range(0, lattice.cellCount()).map(lattice::distanceFromOutside).toArray();

        assertAll(
            () -> assertEquals(HexagonMap.borderRingSize(3), Arrays.stream(distances).filter(distance -> distance == 1).count()),
            () -> assertEquals(1, Arrays.stream(distances).filter(distance -> distance == 4).count()),
            () -> assertEquals(4, Arrays.stream(distances).max().orElseThrow())
        );
    }

    @Test
    void neighbourhoodIsSymmetric() {
        HexLattice lattice = HexLattice.of(4);

        IntStream.range(0, lattice.cellCount()).forEach(cell -> assertNeighboursPointBack(lattice, cell));
    }

    private static void assertNeighboursPointBack(HexLattice lattice, int cell) {
        for (int neighbour : lattice.neighbours(cell)) {
            assertEquals(true, Arrays.stream(lattice.neighbours(neighbour)).anyMatch(back -> back == cell), cell + " <-> " + neighbour);
        }
    }

    @Test
    void cellAtFindsTheCentreAndRejectsCellsOutside() {
        HexLattice lattice = HexLattice.of(2);

        assertAll(
            () -> assertEquals(3, lattice.distanceFromOutside(lattice.cellAt(0, 0))),
            () -> assertEquals(1, lattice.distanceFromOutside(lattice.cellAt(2, -2))),
            () -> assertThrows(IllegalArgumentException.class, () -> lattice.cellAt(3, 0))
        );
    }

    /** Pointy-top, row along +z: +x first, then turning toward +z by 60 degrees a step. */
    @Test
    void stepsRunAroundFromEastTowardSouth() {
        assertAll(
            () -> assertArrayEquals(new int[] {1, 0}, HexLattice.stepAt(0)),
            () -> assertArrayEquals(new int[] {0, 1}, HexLattice.stepAt(1)),
            () -> assertArrayEquals(new int[] {-1, 1}, HexLattice.stepAt(2)),
            () -> assertArrayEquals(new int[] {1, -1}, HexLattice.stepAt(-1)),
            () -> assertArrayEquals(HexLattice.stepAt(0), HexLattice.stepAt(6))
        );
    }

    @Test
    void stepsCountNeighbourMovesFromTheCentre() {
        assertEquals(3, HexLattice.steps(2, -3));
        assertEquals(4, HexLattice.steps(-4, 1));
    }
}
