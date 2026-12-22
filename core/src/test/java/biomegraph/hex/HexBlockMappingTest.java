package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Pointy-top hexes 100 blocks wide: neighbour (1, 0) lies 100 blocks east, (0, 1) 50 east and about 87 south. */
class HexBlockMappingTest {

    private static final int RADIUS = 3;
    private static final int HEX_WIDTH_BLOCKS = 100;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final HexLattice WIDER = HexLattice.of(RADIUS + 1);
    private static final HexBlockMapping MAPPING = new HexBlockMapping(RADIUS, HEX_WIDTH_BLOCKS);
    private static final int CENTRE = LATTICE.cellAt(0, 0);
    private static final double ROW_SPACING_PER_WIDTH = Math.sqrt(3) / 2;
    private static final int FAR = 1_000_000;
    private static final int SAMPLE_STEP = 7;
    private static final int MARGIN_BLOCKS = 600;
    private static final double EDGE_TOLERANCE_BLOCKS = 1e-9;
    private static final int SMALLEST_WIDTH = 2;
    private static final int SMALL_WIDTH_RADIUS = 5;

    @Test
    void theOriginIsTheCentreHex() {
        assertEquals(CENTRE, MAPPING.cellAt(0, 0));
    }

    @Test
    void neighbourCentresLieWhereTheLatticeSaysTheyDo() {
        assertEquals(LATTICE.cellAt(1, 0), MAPPING.cellAt(100, 0));
        assertEquals(LATTICE.cellAt(0, 1), MAPPING.cellAt(50, 87));
        assertEquals(LATTICE.cellAt(-1, 1), MAPPING.cellAt(-50, 87));
    }

    @Test
    void everyCellCentreMapsBackToItsCell() {
        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            assertCentreMapsBack(MAPPING, cell);
        }
    }

    @Test
    void atTheSmallestWidthEveryCellCentreStillMapsBackToItsCell() {
        HexBlockMapping narrow = new HexBlockMapping(SMALL_WIDTH_RADIUS, SMALLEST_WIDTH);
        for (int cell = 0; cell < HexLattice.cellCount(SMALL_WIDTH_RADIUS); cell++) {
            assertCentreMapsBack(narrow, cell);
        }
    }

    /** Inside the map each block takes a hex whose centre is nearest; a block on a hex edge may take either side. */
    @Test
    void aBlockInsideTheMapTakesTheNearestCentre() {
        int reach = RADIUS * HEX_WIDTH_BLOCKS;
        for (int blockX = -reach; blockX <= reach; blockX += SAMPLE_STEP) {
            for (int blockZ = -reach; blockZ <= reach; blockZ += SAMPLE_STEP) {
                assertNearestCentreInsideTheMap(blockX, blockZ);
            }
        }
    }

    @Test
    void beyondTheEdgeTheRimHexTowardTheCentreRepeats() {
        assertEquals(LATTICE.cellAt(RADIUS, 0), MAPPING.cellAt(FAR, 0));
        assertEquals(LATTICE.cellAt(-RADIUS, 0), MAPPING.cellAt(-FAR, 0));
        assertEquals(LATTICE.cellAt(0, RADIUS), MAPPING.cellAt(FAR / 2, (int) Math.round(FAR * ROW_SPACING_PER_WIDTH)));
    }

    @Test
    void everyBlockBeyondTheMapFallsOnARimHex() {
        int reach = RADIUS * HEX_WIDTH_BLOCKS + MARGIN_BLOCKS;
        for (int blockX = -reach; blockX <= reach; blockX += SAMPLE_STEP) {
            for (int blockZ = -reach; blockZ <= reach; blockZ += SAMPLE_STEP) {
                assertRimBeyondTheMap(blockX, blockZ);
            }
        }
    }

    @Test
    void aHexNarrowerThanTwoBlocksIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new HexBlockMapping(RADIUS, SMALLEST_WIDTH - 1));
    }

    private static void assertCentreMapsBack(HexBlockMapping mapping, int cell) {
        BlockColumn centre = mapping.centreOf(cell);

        assertEquals(cell, mapping.cellAt(centre.blockX(), centre.blockZ()), "centre " + centre);
    }

    private static void assertNearestCentreInsideTheMap(int blockX, int blockZ) {
        if (isBeyondTheMap(blockX, blockZ)) {
            return;
        }
        assertEquals(nearestCentreDistance(blockX, blockZ), exactDistance(MAPPING.cellAt(blockX, blockZ), blockX, blockZ), EDGE_TOLERANCE_BLOCKS,
            "block " + blockX + ", " + blockZ);
    }

    private static void assertRimBeyondTheMap(int blockX, int blockZ) {
        if (!isBeyondTheMap(blockX, blockZ)) {
            return;
        }
        assertEquals(RADIUS, LATTICE.distance(MAPPING.cellAt(blockX, blockZ), CENTRE), "block " + blockX + ", " + blockZ);
    }

    /** Beyond the map: the nearest hex of a lattice one ring larger lies on that extra ring. */
    private static boolean isBeyondTheMap(int blockX, int blockZ) {
        int nearest = 0;
        for (int cell = 1; cell < WIDER.cellCount(); cell++) {
            nearest = distance(WIDER, cell, blockX, blockZ) < distance(WIDER, nearest, blockX, blockZ) ? cell : nearest;
        }
        return WIDER.distance(nearest, WIDER.cellAt(0, 0)) > RADIUS;
    }

    private static double nearestCentreDistance(int blockX, int blockZ) {
        double nearest = Double.MAX_VALUE;
        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            nearest = Math.min(nearest, exactDistance(cell, blockX, blockZ));
        }
        return nearest;
    }

    private static double exactDistance(int cell, int blockX, int blockZ) {
        return distance(LATTICE, cell, blockX, blockZ);
    }

    private static double distance(HexLattice lattice, int cell, int blockX, int blockZ) {
        double centreX = HEX_WIDTH_BLOCKS * (lattice.column(cell) + lattice.row(cell) / 2.0);
        double centreZ = HEX_WIDTH_BLOCKS * ROW_SPACING_PER_WIDTH * lattice.row(cell);
        return Math.hypot(blockX - centreX, blockZ - centreZ);
    }
}
