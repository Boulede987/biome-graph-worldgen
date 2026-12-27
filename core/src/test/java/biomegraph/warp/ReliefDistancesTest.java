package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.layout.WorldLayout;

class ReliefDistancesTest {

    private static final BiomeId LAND = new BiomeId("test", "land");
    private static final ReliefId GROUND = new ReliefId("test", "relief/ground");
    private static final ReliefId BLOB = new ReliefId("test", "relief/blob");
    private static final ReliefId ABSENT = new ReliefId("test", "relief/absent");
    private static final int SIDE_QUARTS = 60;
    private static final int BLOB_CENTRE = 30;
    private static final int BLOB_RADIUS_QUARTS = 6;
    private static final int SAMPLE_STEP_BLOCKS = 3;
    /** The 3 by 3 neighbourhood read can miss the true nearest quart by about a block. */
    private static final double FULL_SEARCH_TOLERANCE = 1.0;

    @Test
    void distancesMatchAFullSearchWithinABlock() {
        WorldMap map = blobMap();
        ReliefDistances distances = ReliefDistances.of(map, Set.of(BLOB));
        for (int blockZ = 0; blockZ < SIDE_QUARTS * CellRaster.QUART_BLOCKS; blockZ += SAMPLE_STEP_BLOCKS) {
            for (int blockX = 0; blockX < SIDE_QUARTS * CellRaster.QUART_BLOCKS; blockX += SAMPLE_STEP_BLOCKS) {
                assertEquals(fullSearch(map, blockX, blockZ), distances.blocksTo(BLOB, blockX, blockZ), FULL_SEARCH_TOLERANCE, "block " + blockX + ", " + blockZ);
            }
        }
    }

    @Test
    void theCentreOfAReliefIsAtDistanceZero() {
        int centreBlock = BLOB_CENTRE * CellRaster.QUART_BLOCKS + 1;

        assertEquals(0, ReliefDistances.of(blobMap(), Set.of(BLOB)).blocksTo(BLOB, centreBlock, centreBlock), 1e-9);
    }

    @Test
    void aReliefTheMapLacksIsInfinitelyFar() {
        assertEquals(Double.POSITIVE_INFINITY, ReliefDistances.of(blobMap(), Set.of(ABSENT)).blocksTo(ABSENT, 0, 0));
    }

    @Test
    void askingForAReliefWithoutAFieldNamesIt() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> ReliefDistances.of(blobMap(), Set.of(BLOB)).blocksTo(GROUND, 0, 0));

        assertTrue(error.getMessage().contains(GROUND.toString()), error.getMessage());
    }

    private static double fullSearch(WorldMap map, int blockX, int blockZ) {
        double nearest = Double.POSITIVE_INFINITY;
        for (int row = 0; row < SIDE_QUARTS; row++) {
            for (int column = 0; column < SIDE_QUARTS; column++) {
                if (map.reliefOfQuart(column, row).equals(BLOB)) {
                    double distance = Math.hypot(CellRaster.quartCentre(column) - (blockX + 0.5), CellRaster.quartCentre(row) - (blockZ + 0.5)) - CellRaster.QUART_BLOCKS / 2.0;
                    nearest = Math.min(nearest, Math.max(0, distance));
                }
            }
        }
        return nearest;
    }

    /** A round blob of one relief in ground. */
    private static WorldMap blobMap() {
        int[] cells = new int[SIDE_QUARTS * SIDE_QUARTS];
        boolean[] inside = new boolean[SIDE_QUARTS * SIDE_QUARTS];
        for (int quart = 0; quart < cells.length; quart++) {
            int column = quart % SIDE_QUARTS;
            int row = quart / SIDE_QUARTS;
            cells[quart] = Math.hypot(column - BLOB_CENTRE, row - BLOB_CENTRE) <= BLOB_RADIUS_QUARTS ? 1 : 0;
            inside[quart] = true;
        }
        WorldLayout layout = new WorldLayout(1, List.of(LAND, LAND, LAND, LAND, LAND, LAND, LAND));
        return new WorldMap(layout, CellRaster.of(0, 0, SIDE_QUARTS, SIDE_QUARTS, cells, inside), List.of(GROUND, BLOB, GROUND, GROUND, GROUND, GROUND, GROUND), 0);
    }
}
