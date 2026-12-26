package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;

class EdgeJitterTest {

    private static final int RADIUS = 5;
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final long SEED = 7;
    /** Square blocks: rounding only. */
    private static final double AREA_TOLERANCE = 1e-6;
    private static final double POINT_TOLERANCE = 1e-9;
    private static final List<HexOutline> JITTERED = EdgeJitter.outlines(SEED, JitterSettings.WORLD, MAPPING);

    @Test
    void theMapHexesAndOneRingOfBorderHexesAreOutlined() {
        long mapHexes = JITTERED.stream().filter(HexOutline::insideMap).count();

        assertEquals(HexLattice.cellCount(RADIUS), mapHexes);
        assertEquals(HexLattice.cellCount(RADIUS + 1), JITTERED.size());
    }

    @Test
    void everyMapHexKeepsTheAreaOfAHexagon() {
        for (HexOutline outline : JITTERED) {
            if (outline.insideMap()) {
                assertEquals(MAPPING.hexAreaBlocks(), Math.abs(signedArea(outline)), AREA_TOLERANCE, "cell " + outline.cell());
            }
        }
    }

    @Test
    void withoutJitterEachOutlineIsItsHexagon() {
        for (HexOutline outline : EdgeJitter.outlines(SEED, new JitterSettings(1, 0, 0, 0), MAPPING)) {
            assertEquals(MAPPING.hexAreaBlocks(), Math.abs(signedArea(outline)), AREA_TOLERANCE);
            assertCentredOn(outline);
        }
    }

    /** Each point appears in exactly two outlines along a side (three at a corner): no gap between hexes. */
    @Test
    void neighbouringHexesShareEverySidePoint() {
        Map<String, Integer> outlinesPerPoint = new HashMap<>();
        for (HexOutline outline : JITTERED) {
            for (int point = 0; point < outline.blockX().length; point++) {
                outlinesPerPoint.merge(outline.blockX()[point] + "," + outline.blockZ()[point], 1, Integer::sum);
            }
        }
        long interiorLoners = JITTERED.stream().filter(HexOutline::insideMap)
            .flatMap(outline -> pointKeys(outline).stream()).filter(key -> outlinesPerPoint.get(key) < 2).count();

        assertEquals(0, interiorLoners);
    }

    @Test
    void theSameSeedGivesTheSameOutlines() {
        List<HexOutline> again = EdgeJitter.outlines(SEED, JitterSettings.WORLD, MAPPING);

        for (int index = 0; index < JITTERED.size(); index++) {
            assertArrayEquals(JITTERED.get(index).blockX(), again.get(index).blockX(), POINT_TOLERANCE);
            assertArrayEquals(JITTERED.get(index).blockZ(), again.get(index).blockZ(), POINT_TOLERANCE);
        }
    }

    @Test
    void cornersMayNotMoveHalfASide() {
        JitterSettings tooFar = new JitterSettings(4, 0, MAPPING.hexSideBlocks() / 2, 3);

        assertThrows(IllegalArgumentException.class, () -> EdgeJitter.outlines(SEED, tooFar, MAPPING));
    }

    @Test
    void cornersMayMoveJustUnderHalfASide() {
        JitterSettings justUnder = new JitterSettings(4, JitterSettings.WORLD.sideAmplitudeBlocks(), MAPPING.hexSideBlocks() / 2 - 1, 3);

        assertEquals(HexLattice.cellCount(RADIUS + 1), EdgeJitter.outlines(SEED, justUnder, MAPPING).size());
    }

    private static List<String> pointKeys(HexOutline outline) {
        List<String> keys = new java.util.ArrayList<>();
        for (int point = 0; point < outline.blockX().length; point++) {
            keys.add(outline.blockX()[point] + "," + outline.blockZ()[point]);
        }
        return keys;
    }

    private static void assertCentredOn(HexOutline outline) {
        double sumX = 0;
        double sumZ = 0;
        for (int point = 0; point < outline.blockX().length; point++) {
            sumX += outline.blockX()[point];
            sumZ += outline.blockZ()[point];
        }
        double centreX = sumX / outline.blockX().length;
        double centreZ = sumZ / outline.blockZ().length;

        assertTrue(Math.hypot(centreX, centreZ) <= (RADIUS + 1) * MAPPING.hexWidthBlocks() + 1, "outline centre " + centreX + ", " + centreZ);
        if (outline.insideMap()) {
            assertEquals(outline.cell(), MAPPING.cellAt(centreX, centreZ));
        }
    }

    private static double signedArea(HexOutline outline) {
        double twice = 0;
        int points = outline.blockX().length;
        for (int point = 0; point < points; point++) {
            int next = (point + 1) % points;
            twice += outline.blockX()[point] * outline.blockZ()[next] - outline.blockX()[next] * outline.blockZ()[point];
        }
        return twice / 2;
    }
}
