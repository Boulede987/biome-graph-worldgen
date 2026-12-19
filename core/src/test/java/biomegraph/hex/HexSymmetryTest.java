package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class HexSymmetryTest {

    private static final int RADIUS = 6;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final int IDENTITY = 0;
    private static final int ONE_TURN = 1;
    private static final int HALF_TURN = 3;
    private static final int MIRROR = 6;
    private static final int TURNS_IN_A_CIRCLE = 6;
    private static final int DISC_RADIUS = 2;
    private static final int DISC_CENTRE_COLUMN = 1;
    private static final int DISC_CENTRE_ROW = -2;
    private static final int MAP_CENTRE = LATTICE.cellAt(0, 0);

    static IntStream orientations() {
        return IntStream.range(0, HexSymmetry.ORIENTATIONS);
    }

    @Test
    void orientationZeroLeavesEveryCell() {
        int[] landing = HexSymmetry.wholeMap(LATTICE, IDENTITY);

        for (int cell = 0; cell < landing.length; cell++) {
            assertEquals(cell, landing[cell], "cell " + cell);
        }
    }

    @Test
    void oneTurnMovesAnAxisCellToTheNextAxis() {
        int cell = LATTICE.cellAt(1, 0);

        int landed = HexSymmetry.orient(LATTICE, cell, MAP_CENTRE, ONE_TURN);

        assertEquals(LATTICE.cellAt(0, 1), landed);
    }

    @Test
    void theMirrorSwapsColumnAndRow() {
        int cell = LATTICE.cellAt(1, -2);

        int landed = HexSymmetry.orient(LATTICE, cell, MAP_CENTRE, MIRROR);

        assertEquals(LATTICE.cellAt(-2, 1), landed);
    }

    @Test
    void aHalfTurnSendsACellToTheOppositeSide() {
        int cell = LATTICE.cellAt(2, -1);

        int landed = HexSymmetry.orient(LATTICE, cell, MAP_CENTRE, HALF_TURN);

        assertEquals(LATTICE.cellAt(-2, 1), landed);
    }

    @Test
    void sixTurnsComeBackToTheStart() {
        int[] once = HexSymmetry.wholeMap(LATTICE, ONE_TURN);

        for (int cell = 0; cell < once.length; cell++) {
            assertEquals(cell, landingAfterTurns(once, cell, TURNS_IN_A_CIRCLE), "cell " + cell);
        }
    }

    @Test
    void aMirrorTwiceComesBackToTheStart() {
        int[] mirror = HexSymmetry.wholeMap(LATTICE, MIRROR);

        for (int cell = 0; cell < mirror.length; cell++) {
            assertEquals(cell, mirror[mirror[cell]], "cell " + cell);
        }
    }

    @Test
    void theTwelveOrientationsAreTwelveDifferentMaps() {
        Set<String> maps = new HashSet<>();

        orientations().forEach(orientation -> maps.add(Arrays.toString(HexSymmetry.wholeMap(LATTICE, orientation))));

        assertEquals(HexSymmetry.ORIENTATIONS, maps.size());
    }

    @ParameterizedTest
    @MethodSource("orientations")
    void everyOrientationKeepsNeighboursTogether(int orientation) {
        int[] landing = HexSymmetry.wholeMap(LATTICE, orientation);

        assertEquals(LATTICE.cellCount(), Arrays.stream(landing).distinct().count(), "two cells land on one");
        for (int cell = 0; cell < landing.length; cell++) {
            assertNeighboursStayNeighbours(landing, cell);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {ONE_TURN, MIRROR})
    void aDiscTurnsOntoItselfAboutItsOwnCentre(int orientation) {
        int centre = LATTICE.cellAt(DISC_CENTRE_COLUMN, DISC_CENTRE_ROW);

        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            if (LATTICE.distance(cell, centre) <= DISC_RADIUS) {
                assertTrue(LATTICE.distance(HexSymmetry.orient(LATTICE, cell, centre, orientation), centre) <= DISC_RADIUS, "cell " + cell);
            }
        }
    }

    @Test
    void aTurnAboutAnotherCentreMovesCellsAroundThatCentre() {
        int centre = LATTICE.cellAt(DISC_CENTRE_COLUMN, DISC_CENTRE_ROW);
        int cell = LATTICE.cellAt(DISC_CENTRE_COLUMN + 1, DISC_CENTRE_ROW);

        int landed = HexSymmetry.orient(LATTICE, cell, centre, ONE_TURN);

        assertEquals(LATTICE.cellAt(DISC_CENTRE_COLUMN, DISC_CENTRE_ROW + 1), landed);
    }

    @Test
    void anOrientationOutsideTheTwelveIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> HexSymmetry.orient(LATTICE, MAP_CENTRE, MAP_CENTRE, HexSymmetry.ORIENTATIONS));
        assertThrows(IllegalArgumentException.class, () -> HexSymmetry.orient(LATTICE, MAP_CENTRE, MAP_CENTRE, -1));
        assertThrows(IllegalArgumentException.class, () -> HexSymmetry.wholeMap(LATTICE, HexSymmetry.ORIENTATIONS));
    }

    @Test
    void aCellTurnedOffTheMapIsRejected() {
        int centreNearTheRim = LATTICE.cellAt(RADIUS - 1, 0);
        int corner = LATTICE.cellAt(RADIUS, -RADIUS);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> HexSymmetry.orient(LATTICE, corner, centreNearTheRim, ONE_TURN));

        assertTrue(error.getMessage().contains("outside"), error.getMessage());
    }

    private static int landingAfterTurns(int[] once, int cell, int turns) {
        int position = cell;
        for (int turn = 0; turn < turns; turn++) {
            position = once[position];
        }
        return position;
    }

    private static void assertNeighboursStayNeighbours(int[] landing, int cell) {
        for (int neighbour : LATTICE.neighbours(cell)) {
            assertEquals(1, LATTICE.distance(landing[cell], landing[neighbour]), "cells " + cell + " and " + neighbour);
        }
    }
}
