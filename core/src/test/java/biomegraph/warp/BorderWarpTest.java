package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

class BorderWarpTest {

    private static final long SEED = 7;
    private static final double STRONG = 30;
    private static final int POINTS = 200;
    private static final double SPREAD_BLOCKS = 4_000;
    private static final double STEP_BLOCKS = 0.5;
    /** RK4 with 8 steps keeps area to well within this. */
    private static final double AREA_SCALE_TOLERANCE = 1e-3;

    @Test
    void zeroStrengthMovesNothing() {
        BorderWarp none = BorderWarp.of(SEED, 0, WarpSettings.WORLD);

        assertEquals(new BentPoint(123.5, -77.25), none.bentPoint(123.5, -77.25));
        assertEquals(0, none.maximumDisplacementBlocks());
    }

    @Test
    void theSameSeedBendsTheSameWayAndAnotherSeedDifferently() {
        BentPoint first = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD).bentPoint(500, 300);

        assertEquals(first, BorderWarp.of(SEED, STRONG, WarpSettings.WORLD).bentPoint(500, 300));
        assertNotEquals(first, BorderWarp.of(SEED + 1, STRONG, WarpSettings.WORLD).bentPoint(500, 300));
    }

    @Test
    void noPointMovesFartherThanTheBound() {
        BorderWarp warp = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);
        SplittableRandom random = new SplittableRandom(SEED);
        for (int point = 0; point < POINTS; point++) {
            assertWithinBound(warp, random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS), random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS));
        }
    }

    /** The flow keeps area and never folds: its local area scale stays 1, never near 0 or negative. */
    @Test
    void theBendKeepsAreaEverywhere() {
        BorderWarp warp = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);
        SplittableRandom random = new SplittableRandom(SEED + 1);
        for (int point = 0; point < POINTS; point++) {
            double blockX = random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS);
            double blockZ = random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS);

            assertEquals(1, areaScale(warp, blockX, blockZ), AREA_SCALE_TOLERANCE, "at " + blockX + ", " + blockZ);
        }
    }

    @Test
    void aStrongBendMovesPointsByTensOfBlocks() {
        BorderWarp warp = BorderWarp.of(SEED, STRONG, WarpSettings.WORLD);
        SplittableRandom random = new SplittableRandom(SEED + 2);
        double total = 0;
        for (int point = 0; point < POINTS; point++) {
            total += displacement(warp, random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS), random.nextDouble(-SPREAD_BLOCKS, SPREAD_BLOCKS));
        }

        assertTrue(total / POINTS > 10, "mean displacement " + total / POINTS);
    }

    private static void assertWithinBound(BorderWarp warp, double blockX, double blockZ) {
        assertTrue(displacement(warp, blockX, blockZ) <= warp.maximumDisplacementBlocks(), "at " + blockX + ", " + blockZ);
    }

    private static double displacement(BorderWarp warp, double blockX, double blockZ) {
        BentPoint bent = warp.bentPoint(blockX, blockZ);
        return Math.hypot(bent.blockX() - blockX, bent.blockZ() - blockZ);
    }

    /** Determinant of the bend's Jacobian, by central differences. */
    private static double areaScale(BorderWarp warp, double blockX, double blockZ) {
        BentPoint east = warp.bentPoint(blockX + STEP_BLOCKS, blockZ);
        BentPoint west = warp.bentPoint(blockX - STEP_BLOCKS, blockZ);
        BentPoint south = warp.bentPoint(blockX, blockZ + STEP_BLOCKS);
        BentPoint north = warp.bentPoint(blockX, blockZ - STEP_BLOCKS);
        double xByX = (east.blockX() - west.blockX()) / (2 * STEP_BLOCKS);
        double zByX = (east.blockZ() - west.blockZ()) / (2 * STEP_BLOCKS);
        double xByZ = (south.blockX() - north.blockX()) / (2 * STEP_BLOCKS);
        double zByZ = (south.blockZ() - north.blockZ()) / (2 * STEP_BLOCKS);
        return xByX * zByZ - xByZ * zByX;
    }
}
