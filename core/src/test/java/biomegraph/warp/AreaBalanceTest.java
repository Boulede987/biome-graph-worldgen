package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexLattice;

class AreaBalanceTest {

    private static final HexLattice LATTICE = HexLattice.of(2);
    private static final double TOLERANCE = 1e-9;

    /** 6 p(h) - sum of the neighbours' p = imbalance(h), hexes beyond the map at 0. */
    @Test
    void thePotentialsSolveTheHexLaplacian() {
        double[] imbalance = new double[LATTICE.cellCount()];
        imbalance[LATTICE.cellAt(0, 0)] = 120;
        imbalance[LATTICE.cellAt(2, -1)] = -45;

        double[] potentials = AreaBalance.potentials(LATTICE, imbalance);

        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            double neighbours = 0;
            for (int neighbour : LATTICE.neighbours(cell)) {
                neighbours += potentials[neighbour];
            }
            assertEquals(imbalance[cell], 6 * potentials[cell] - neighbours, TOLERANCE, "cell " + cell);
        }
    }

    @Test
    void oneImbalancePerCellIsNeeded() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> AreaBalance.potentials(LATTICE, new double[3]));

        assertTrue(error.getMessage().contains("19 cells, got 3"), error.getMessage());
    }
}
