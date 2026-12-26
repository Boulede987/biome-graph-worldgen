package biomegraph.hex;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    void aPointBetweenBlocksTakesTheHexAroundIt() {
        assertEquals(LATTICE.cellAt(1, 0), MAPPING.cellAt(HEX_WIDTH_BLOCKS * 0.9, 0.4));
        assertEquals(CENTRE, MAPPING.cellAt(HEX_WIDTH_BLOCKS * 0.4, -0.4));
    }

    /** Farthest in x at a side of the east hex, in z at the tip of a bottom hex. */
    @Test
    void insideTheMapEndsAtTheOutermostHexes() {
        assertTrue(MAPPING.isInsideMap(MAPPING.extentXBlocks() - 1, 0));
        assertFalse(MAPPING.isInsideMap(MAPPING.extentXBlocks() + 1, 0));
        int bottomTipX = MAPPING.centreOf(LATTICE.cellAt(0, RADIUS)).blockX();
        assertTrue(MAPPING.isInsideMap(bottomTipX, MAPPING.extentZBlocks() - 1));
        assertFalse(MAPPING.isInsideMap(bottomTipX, MAPPING.extentZBlocks() + 1));
    }

    @Test
    void oneHexHasTheAreaAndSideOfARegularHexagon() {
        double side = HEX_WIDTH_BLOCKS / Math.sqrt(3);

        assertEquals(side, MAPPING.hexSideBlocks(), EDGE_TOLERANCE_BLOCKS);
        assertEquals(3 * Math.sqrt(3) / 2 * side * side, MAPPING.hexAreaBlocks(), EDGE_TOLERANCE_BLOCKS);
    }

    /** Inside the map too, the rim hex is the one in the point's direction, as beyond it. */
    @Test
    void theRimHexOfAPointLiesInItsDirection() {
        assertEquals(LATTICE.cellAt(RADIUS, 0), MAPPING.rimCellAt(HEX_WIDTH_BLOCKS * 0.5, 0));
        assertEquals(MAPPING.cellAt(FAR, 0), MAPPING.rimCellAt(HEX_WIDTH_BLOCKS * 0.5, 0));
    }

    @Test
    void theRimHexLiesInTheDirectionOfPointsWestAndNorth() {
        assertEquals(LATTICE.cellAt(-RADIUS, 0), MAPPING.rimCellAt(-HEX_WIDTH_BLOCKS * 0.5, 0));
        assertEquals(LATTICE.cellAt(0, -RADIUS), MAPPING.rimCellAt(-HEX_WIDTH_BLOCKS * 0.25, -HEX_WIDTH_BLOCKS * ROW_SPACING_PER_WIDTH * 0.5));
    }

    /** Beyond the map, the rim hex of a point is the cell the block there reads. */
    @Test
    void beyondTheMapTheRimHexIsTheBlocksCell() {
        for (int blockX = -FAR; blockX <= FAR; blockX += FAR / SAMPLE_STEP) {
            assertEquals(MAPPING.cellAt(blockX, -FAR), MAPPING.rimCellAt(blockX, -FAR), "block " + blockX);
        }
    }

    @Test
    void theMapCentreHasNoRimHex() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> MAPPING.rimCellAt(0, 0));

        assertTrue(error.getMessage().contains("0.0, 0.0"), error.getMessage());
    }

    @Test
    void exactCentresMatchTheRoundedOnes() {
        BlockColumn rounded = MAPPING.centreOf(LATTICE.cellAt(1, 1));

        assertEquals(rounded.blockX(), MAPPING.centreXBlocks(1, 1), 1);
        assertEquals(rounded.blockZ(), MAPPING.centreZBlocks(1), 1);
        assertEquals(HEX_WIDTH_BLOCKS * 1.5, MAPPING.centreXBlocks(1, 1), EDGE_TOLERANCE_BLOCKS);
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
