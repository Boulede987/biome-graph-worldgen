package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.layout.WorldLayout;

class ReliefWeightsTest {

    private static final BiomeId LAND = new BiomeId("test", "land");
    private static final ReliefId PLAINS = new ReliefId("test", "relief/plains");
    private static final ReliefId FLAT = new ReliefId("test", "relief/flat");
    private static final List<ReliefId> ORDER = List.of(FLAT, PLAINS);
    private static final int WIDTH_QUARTS = 40;
    /** Quarts 0..19 read hex 0 (plains), 20..39 hex 1 (flat): the border lies at block x 80. */
    private static final int BORDER_BLOCK_X = 80;
    private static final WorldMap MAP = twoReliefMap();
    private static final int BLEND_BLOCKS = 24;
    private static final double SMOOTH_STEP_PER_BLOCK = 0.1;
    private static final double TOLERANCE = 1e-9;
    /** The columns either side of the border lie half a block from it. */
    private static final double NEAR_HALF = 0.005;

    @Test
    void deepInsideARegionOnlyItsReliefWeighs() {
        double[] weights = weightsAt(new ReliefWeights(MAP, ORDER, Map.of(PLAINS, BLEND_BLOCKS, FLAT, BLEND_BLOCKS)), 10);

        assertEquals(0, weights[0], TOLERANCE);
        assertEquals(1, weights[1], TOLERANCE);
    }

    @Test
    void atTheBorderBothReliefsWeighHalf() {
        ReliefWeights blending = new ReliefWeights(MAP, ORDER, Map.of(PLAINS, BLEND_BLOCKS, FLAT, BLEND_BLOCKS));

        assertEquals(0.5, weightsAt(blending, BORDER_BLOCK_X - 1)[1], NEAR_HALF);
        assertEquals(0.5, weightsAt(blending, BORDER_BLOCK_X)[1], NEAR_HALF);
    }

    @Test
    void weightsSumToOneAndChangeSmoothlyAcrossTheBorder() {
        ReliefWeights blending = new ReliefWeights(MAP, ORDER, Map.of(PLAINS, BLEND_BLOCKS, FLAT, BLEND_BLOCKS));
        double previous = weightsAt(blending, BORDER_BLOCK_X - BLEND_BLOCKS - 4)[1];
        for (int blockX = BORDER_BLOCK_X - BLEND_BLOCKS - 3; blockX <= BORDER_BLOCK_X + BLEND_BLOCKS + 4; blockX++) {
            double[] weights = weightsAt(blending, blockX);

            assertEquals(1, weights[0] + weights[1], TOLERANCE, "block x " + blockX);
            assertTrue(Math.abs(weights[1] - previous) <= SMOOTH_STEP_PER_BLOCK, "block x " + blockX + ": " + previous + " to " + weights[1]);
            previous = weights[1];
        }
    }

    @Test
    void aWidthOfZeroGivesAStep() {
        ReliefWeights step = new ReliefWeights(MAP, ORDER, Map.of(PLAINS, 0, FLAT, 0));

        assertEquals(1, weightsAt(step, BORDER_BLOCK_X - 1)[1], TOLERANCE);
        assertEquals(0, weightsAt(step, BORDER_BLOCK_X)[1], TOLERANCE);
    }

    @Test
    void aMapReliefMissingFromTheBlendIsNamed() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new ReliefWeights(MAP, List.of(FLAT), Map.of(FLAT, BLEND_BLOCKS)));

        assertTrue(error.getMessage().contains("relief " + PLAINS), error.getMessage());
    }

    private static double[] weightsAt(ReliefWeights weights, int blockX) {
        double[] result = new double[ORDER.size()];
        weights.at(blockX, 0, result);
        return result;
    }

    private static WorldMap twoReliefMap() {
        int[] cells = new int[WIDTH_QUARTS];
        boolean[] inside = new boolean[WIDTH_QUARTS];
        for (int quart = 0; quart < WIDTH_QUARTS; quart++) {
            cells[quart] = quart < WIDTH_QUARTS / 2 ? 0 : 1;
            inside[quart] = true;
        }
        WorldLayout layout = new WorldLayout(1, List.of(LAND, LAND, LAND, LAND, LAND, LAND, LAND));
        return new WorldMap(layout, CellRaster.of(0, 0, WIDTH_QUARTS, 1, cells, inside), List.of(PLAINS, FLAT, FLAT, FLAT, FLAT, FLAT, FLAT), 0);
    }
}
