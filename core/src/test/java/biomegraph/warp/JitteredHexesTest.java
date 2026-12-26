package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;

class JitteredHexesTest {

    private static final int RADIUS = 6;
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final long SEED = 3;
    private static final int[] PROBE_BLOCKS = {-310, -77, 0, 54, 211};

    @Test
    void withoutJitterAHexCentreReadsItsHex() {
        JitteredHexes hexes = JitteredHexes.draw(SEED, new JitterSettings(1, 0, 0, 0), MAPPING);

        for (int cell = 0; cell < HexLattice.cellCount(RADIUS); cell += 9) {
            int sample = hexes.sampleAt(MAPPING.centreOf(cell).blockX(), MAPPING.centreOf(cell).blockZ());
            assertEquals(cell, hexes.cellOfSample(sample));
            assertTrue(hexes.isInsideMap(sample));
        }
    }

    @Test
    void everyPointOfTheMapIsDrawn() {
        JitteredHexes hexes = JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING);

        for (int blockX : PROBE_BLOCKS) {
            for (int blockZ : PROBE_BLOCKS) {
                assertTrue(hexes.sampleAt(blockX, blockZ) >= 0, "block " + blockX + ", " + blockZ);
            }
        }
    }

    @Test
    void theBorderRingIsDrawnAsBorder() {
        JitteredHexes hexes = JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING);
        int sample = hexes.sampleAt(MAPPING.extentXBlocks() + MAPPING.hexWidthBlocks() / 2.0, 0);

        assertEquals(HexOutline.BORDER, hexes.cellOfSample(sample));
        assertFalse(hexes.isInsideMap(sample));
    }

    @Test
    void farBeyondTheBorderRingNothingIsDrawn() {
        JitteredHexes hexes = JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING);
        double far = MAPPING.extentXBlocks() + 3 * MAPPING.hexWidthBlocks();

        assertEquals(JitteredHexes.NOT_DRAWN, hexes.sampleAt(far, 0));
    }

    /** Past the ring's outer corners, inside the drawn rectangle: beyond, not a gap. */
    @Test
    void theCornersOfTheDrawnRectangleAreBeyondTheRing() {
        JitteredHexes hexes = JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING);

        assertEquals(JitteredHexes.NOT_DRAWN, hexes.sampleAt(MAPPING.extentXBlocks() + MAPPING.hexWidthBlocks() / 2.0, MAPPING.extentZBlocks()));
    }

    @Test
    void aGapNextToAMapHexIsRecorded() {
        int centre = HexLattice.of(RADIUS).cellAt(0, 0);
        List<HexOutline> outlines = new ArrayList<>(EdgeJitter.outlines(SEED, JitterSettings.WORLD, MAPPING));
        outlines.removeIf(outline -> outline.cell() == centre);

        JitteredHexes hexes = JitteredHexes.drawn(outlines, MAPPING);

        assertFalse(hexes.gapsNextToMap().isEmpty());
        assertTrue(hexes.gapsNextToMap().stream().allMatch(gap -> gap.cell() != centre), hexes.gapsNextToMap().toString());
    }

    @Test
    void theWorldJitterLeavesNoGapNextToTheMapHere() {
        assertEquals(List.of(), JitteredHexes.draw(SEED, JitterSettings.WORLD, MAPPING).gapsNextToMap());
    }
}
