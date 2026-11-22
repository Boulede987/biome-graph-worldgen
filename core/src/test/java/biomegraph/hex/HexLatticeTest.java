package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertAll;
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
    void edgesListEachNeighbourPairOnce() {
        HexLattice lattice = HexLattice.of(3);
        int neighbourSlots = IntStream.range(0, lattice.cellCount()).map(cell -> lattice.neighbours(cell).length).sum();

        assertAll(
            () -> assertEquals(neighbourSlots / 2, lattice.edges().size()),
            () -> lattice.edges().forEach(edge -> assertEquals(true, edge.first() < edge.second()))
        );
    }

    @Test
    void neighbourhoodIsSymmetric() {
        HexLattice lattice = HexLattice.of(4);

        for (HexEdge edge : lattice.edges()) {
            assertAll(
                () -> assertEquals(true, Arrays.stream(lattice.neighbours(edge.first())).anyMatch(cell -> cell == edge.second())),
                () -> assertEquals(true, Arrays.stream(lattice.neighbours(edge.second())).anyMatch(cell -> cell == edge.first()))
            );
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
}
