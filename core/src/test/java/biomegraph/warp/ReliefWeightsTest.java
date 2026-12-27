package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.layout.WorldLayout;

class ReliefWeightsTest {

    private static final BiomeId LAND = new BiomeId("test", "land");
    private static final ReliefId FLAT_RELIEF = new ReliefId("test", "relief/flat");
    private static final ReliefId PEAKS_RELIEF = new ReliefId("test", "relief/peaks");
    private static final ReliefId PLAINS_RELIEF = new ReliefId("test", "relief/plains");
    /** In order of the strip, west to east; the indices below follow it. */
    private static final List<ReliefId> ORDER = List.of(FLAT_RELIEF, PEAKS_RELIEF, PLAINS_RELIEF);
    private static final int FLAT = 0;
    private static final int PEAKS = 1;
    private static final int PLAINS = 2;
    /** A radius-1 layout holds 7 cells: the three strip regions and 4 never on the strip. */
    private static final int LAYOUT_RADIUS = 1;
    private static final int UNUSED_CELLS = 4;
    private static final int ORIGIN_QUART = 0;
    private static final int SPAWN_CELL = 0;
    private static final int STRIP_QUARTS = 200;
    private static final int PEAKS_FROM = 200;
    private static final int PLAINS_FROM = 600;
    /** Peaks only 120 blocks wide, so both neighbours lie within its rise at its middle. */
    private static final int NARROW_PLAINS_FROM = 320;
    private static final int DEEP_INSIDE_PEAKS = 400;
    /** Past the rise distance by more than a quart, out of reach of distance rounding. */
    private static final int SETTLED_BLOCKS = 4;
    private static final int BLEND_BLOCKS = 24;
    private static final int NO_RISE = 0;
    private static final int RISE_BLOCKS = 96;
    private static final int SLOPES_RISE_BLOCKS = 64;
    private static final int FLAT_BASE = 63;
    private static final int PLAINS_BASE = 69;
    private static final double UNSCALED = 1;
    private static final double PEAKS_HEIGHT_SCALE = 1.8;
    /** Lower than MIN_SCALE times any relief's height scale, so the border scale is clamped. */
    private static final double FILM_HEIGHT_SCALE = 0.01;
    private static final double TOLERANCE = 1e-9;
    /** The columns either side of a border lie half a block from it. */
    private static final double NEAR_HALF = 0.03;
    /** Distances come from quart centres, a block or so off a column's own. */
    private static final double DISTANCE_ROUNDING = 0.03;
    /** The steepest falloff slope is 1.5 / 24 per block; allow for quart rounding. */
    private static final double MAX_WEIGHT_STEP = 0.08;
    /** A summit 150 blocks above the base, squashed by a scale growing over 96 blocks. */
    private static final double SAMPLED_Y = 213;
    private static final double MAX_SCALE_STEP = 0.05;
    /** Smoothstep at half the rise distance. */
    private static final double HALF_CLOSENESS = 0.5;

    @Test
    void deepInsideARegionOnlyItsReliefWeighsUnsquashed() {
        ReliefColumn column = columnAt(strip(BLEND_BLOCKS), DEEP_INSIDE_PEAKS);

        assertEquals(1, column.weight(PEAKS), TOLERANCE);
        assertEquals(1, column.scale(PEAKS), TOLERANCE);
        assertEquals(SAMPLED_Y, column.sampledHeight(PEAKS, SAMPLED_Y), TOLERANCE);
    }

    @Test
    void reliefsMeetHalfAndHalfAtTheirBorder() {
        ReliefWeights weights = strip(BLEND_BLOCKS);

        assertEquals(0.5, columnAt(weights, PEAKS_FROM - 1).weight(FLAT), NEAR_HALF);
        assertEquals(0.5, columnAt(weights, PEAKS_FROM).weight(PEAKS), NEAR_HALF);
    }

    @Test
    void aRisingReliefIsAllButFlatAtTheBaseOfItsNeighbourAtTheBorder() {
        ReliefColumn border = columnAt(strip(BLEND_BLOCKS), PEAKS_FROM);

        assertEquals(ReliefWeights.MIN_SCALE, border.scale(PEAKS), 0.001);
        assertEquals(FLAT_BASE, border.base(PEAKS), TOLERANCE);
    }

    @Test
    void aRisingReliefIsHalfGrownAtHalfItsRiseDistance() {
        double halfway = columnAt(strip(BLEND_BLOCKS), PEAKS_FROM + RISE_BLOCKS / 2).scale(PEAKS);

        assertEquals(ReliefWeights.MIN_SCALE + (1 - ReliefWeights.MIN_SCALE) * HALF_CLOSENESS, halfway, DISTANCE_ROUNDING);
    }

    @Test
    void aRisingReliefIsFullyGrownPastItsRiseDistance() {
        assertEquals(1, columnAt(strip(BLEND_BLOCKS), PEAKS_FROM + RISE_BLOCKS + SETTLED_BLOCKS).scale(PEAKS), TOLERANCE);
    }

    @Test
    void theBaseWeighsEveryNeighbourWithinTheRise() {
        double middle = columnAt(narrowPeaks(), (PEAKS_FROM + NARROW_PLAINS_FROM) / 2).base(PEAKS);

        assertEquals((FLAT_BASE + PLAINS_BASE) / 2.0, middle, 0.1);
    }

    @Test
    void weightsSumToOneAndHeightsStayContinuousAcrossTheStrip() {
        assertContinuous(strip(BLEND_BLOCKS), "strip");
    }

    @Test
    void weightsSumToOneAndHeightsStayContinuousAcrossNarrowPeaks() {
        assertContinuous(narrowPeaks(), "narrow peaks");
    }

    @Test
    void aTallerRisingReliefMeetsALowerOneAtTheirHeightRatio() {
        ReliefWeights weights = peaksOver(UNSCALED);
        ReliefColumn border = columnAt(weights, PLAINS_FROM - 1);

        assertEquals(1 / PEAKS_HEIGHT_SCALE, border.scale(PEAKS), 0.001);
        assertEquals(1, border.scale(PLAINS), TOLERANCE);
        assertEquals(1, columnAt(weights, PLAINS_FROM - RISE_BLOCKS - SETTLED_BLOCKS).scale(PEAKS), TOLERANCE);
    }

    @Test
    void aHeightRatioBelowTheMinimumScaleIsClampedToIt() {
        ReliefColumn border = columnAt(peaksOver(FILM_HEIGHT_SCALE), PLAINS_FROM - 1);

        assertEquals(ReliefWeights.MIN_SCALE, border.scale(PEAKS), 0.001);
    }

    @Test
    void heightsStayContinuousWhereATallerRisingReliefMeetsALowerOne() {
        assertContinuous(peaksOver(UNSCALED), "peaks over slopes");
    }

    @Test
    void aWidthOfZeroGivesAStep() {
        ReliefWeights step = strip(0);

        assertEquals(1, columnAt(step, PEAKS_FROM - 1).weight(FLAT), TOLERANCE);
        assertEquals(1, columnAt(step, PEAKS_FROM).weight(PEAKS), TOLERANCE);
    }

    @Test
    void aReliefWithoutBlendingIsNamed() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> new ReliefWeights(stripMap(PLAINS_FROM), ORDER, Map.of(FLAT_RELIEF, unrisen(BLEND_BLOCKS, FLAT_BASE))));

        assertTrue(error.getMessage().contains("no blending given for relief " + PEAKS_RELIEF), error.getMessage());
    }

    @Test
    void aMapReliefMissingFromTheOrderIsNamed() {
        List<ReliefId> withoutPlains = List.of(FLAT_RELIEF, PEAKS_RELIEF);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> new ReliefWeights(stripMap(PLAINS_FROM), withoutPlains, blending(BLEND_BLOCKS)));

        assertTrue(error.getMessage().contains("uses relief " + PLAINS_RELIEF), error.getMessage());
    }

    @Test
    void aReliefListedTwiceIsRejected() {
        List<ReliefId> twice = List.of(FLAT_RELIEF, PEAKS_RELIEF, PLAINS_RELIEF, PEAKS_RELIEF);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> new ReliefWeights(stripMap(PLAINS_FROM), twice, blending(BLEND_BLOCKS)));

        assertTrue(error.getMessage().contains(twice.toString()), error.getMessage());
    }

    @Test
    void aColumnOfTheWrongSizeIsRejectedWithBothCounts() {
        ReliefWeights weights = strip(BLEND_BLOCKS);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> weights.at(0, 0, new ReliefColumn(ORDER.size() + 1)));

        assertTrue(error.getMessage().contains("holds " + (ORDER.size() + 1) + " reliefs, the weights " + ORDER.size()), error.getMessage());
    }

    private static void assertContinuous(ReliefWeights weights, String label) {
        ReliefColumn previous = columnAt(weights, 0);
        for (int blockX = 1; blockX < STRIP_QUARTS * CellRaster.QUART_BLOCKS; blockX++) {
            ReliefColumn current = columnAt(weights, blockX);

            assertEquals(1, current.weight(FLAT) + current.weight(PEAKS) + current.weight(PLAINS), TOLERANCE, label + ", block x " + blockX);
            assertSmallSteps(previous, current, label + ", block x " + blockX);
            previous = current;
        }
    }

    private static void assertSmallSteps(ReliefColumn previous, ReliefColumn current, String where) {
        for (int relief = 0; relief < ORDER.size(); relief++) {
            double weightStep = Math.abs(current.weight(relief) - previous.weight(relief));
            assertTrue(weightStep <= MAX_WEIGHT_STEP, where + ", relief " + relief + " weight " + previous.weight(relief) + " to " + current.weight(relief));
        }
        double scaleStep = Math.abs(current.scale(PEAKS) - previous.scale(PEAKS));
        assertTrue(scaleStep <= MAX_SCALE_STEP, where + ", peaks scale " + previous.scale(PEAKS) + " to " + current.scale(PEAKS));
        if (current.weight(PEAKS) > 0 && previous.weight(PEAKS) > 0) {
            double heightStep = Math.abs(squashedSummit(current) - squashedSummit(previous));
            assertTrue(heightStep <= SAMPLED_Y * MAX_SCALE_STEP, where + ", squashed peak height step " + heightStep);
        }
    }

    /** Where a peaks summit at {@code SAMPLED_Y} lands once squashed: the inverse of the sampled height. */
    private static double squashedSummit(ReliefColumn column) {
        return column.base(PEAKS) + column.scale(PEAKS) * (SAMPLED_Y - column.base(PEAKS));
    }

    private static ReliefWeights strip(int blendBlocks) {
        return new ReliefWeights(stripMap(PLAINS_FROM), ORDER, blending(blendBlocks));
    }

    private static ReliefWeights narrowPeaks() {
        return new ReliefWeights(stripMap(NARROW_PLAINS_FROM), ORDER, blending(BLEND_BLOCKS));
    }

    private static Map<ReliefId, ReliefBlending> blending(int blendBlocks) {
        return Map.of(FLAT_RELIEF, unrisen(blendBlocks, FLAT_BASE), PEAKS_RELIEF, new ReliefBlending(blendBlocks, RISE_BLOCKS, FLAT_BASE, UNSCALED),
            PLAINS_RELIEF, unrisen(blendBlocks, PLAINS_BASE));
    }

    private static ReliefBlending unrisen(int blendBlocks, int baseHeight) {
        return new ReliefBlending(blendBlocks, NO_RISE, baseHeight, UNSCALED);
    }

    /** The strip with its east relief rising too, stretched by {@code eastHeightScale} against the peaks' 1.8. */
    private static ReliefWeights peaksOver(double eastHeightScale) {
        Map<ReliefId, ReliefBlending> blending = Map.of(FLAT_RELIEF, unrisen(BLEND_BLOCKS, FLAT_BASE),
            PEAKS_RELIEF, new ReliefBlending(BLEND_BLOCKS, RISE_BLOCKS, FLAT_BASE, PEAKS_HEIGHT_SCALE),
            PLAINS_RELIEF, new ReliefBlending(BLEND_BLOCKS, SLOPES_RISE_BLOCKS, FLAT_BASE, eastHeightScale));
        return new ReliefWeights(stripMap(PLAINS_FROM), ORDER, blending);
    }

    private static WorldMap stripMap(int plainsFrom) {
        int[] cells = new int[STRIP_QUARTS];
        boolean[] inside = new boolean[STRIP_QUARTS];
        for (int quart = 0; quart < STRIP_QUARTS; quart++) {
            int blockX = quart * CellRaster.QUART_BLOCKS;
            cells[quart] = blockX < PEAKS_FROM ? FLAT : blockX < plainsFrom ? PEAKS : PLAINS;
            inside[quart] = true;
        }
        int cellCount = ORDER.size() + UNUSED_CELLS;
        WorldLayout layout = new WorldLayout(LAYOUT_RADIUS, Collections.nCopies(cellCount, LAND));
        List<ReliefId> reliefByCell = new ArrayList<>(ORDER);
        reliefByCell.addAll(Collections.nCopies(UNUSED_CELLS, FLAT_RELIEF));
        return new WorldMap(layout, CellRaster.of(ORIGIN_QUART, ORIGIN_QUART, STRIP_QUARTS, 1, cells, inside), reliefByCell, SPAWN_CELL);
    }

    private static ReliefColumn columnAt(ReliefWeights weights, int blockX) {
        ReliefColumn column = new ReliefColumn(ORDER.size());
        weights.at(blockX, 0, column);
        return column;
    }
}
