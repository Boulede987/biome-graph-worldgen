package biomegraph.layout;

import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexLattice;

class WorldLayoutTest {

    private static final int RADIUS = 2;

    @Test
    void aBiomeListOfTheWrongLengthIsRejectedWithBothCounts() {
        int cells = HexLattice.cellCount(RADIUS);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> new WorldLayout(RADIUS, Collections.nCopies(cells - 1, SEA)));

        assertTrue(error.getMessage().contains("radius " + RADIUS + " has " + cells + " hexes, got " + (cells - 1)), error.getMessage());
    }
}
