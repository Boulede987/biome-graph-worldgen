package biomegraph.warp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class WorldBenderTest {

    private static final int RADIUS = 4;
    private static final int BIOMES = 6;
    private static final long LAYOUT_SEED = 5;
    private static final long PLAYER_SEED = 42;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, LAYOUT_SEED);
    private static final HexGraph GRAPH = HexGraph.of(WitnessGraphs.exact(WORLD));
    private static final JitterSettings NO_JITTER = new JitterSettings(1, 0, 0, 0);
    /** Few waves and steps, a bend moving points by more than a hex: tears regions apart at full scale. */
    private static final WarpSettings TEARING = new WarpSettings(8, 40, 1_200, 0.8, 2, 400, NO_JITTER, List.of(1.0));
    /** Corners would cross their neighbours': drawing the jitter fails. */
    private static final JitterSettings CORNERS_TOO_FAR = new JitterSettings(1, 0, 40, 0);
    /** This world shaped by the world setting: changes when the shaping changes, or differs between runs or machines. */
    private static final String PINNED_FINGERPRINT = "450acc6c8d05b5dd8e2f41b40c982d5d869973bb01ed930a60b8a158918839da";
    private static final int THREADS = 2;

    @Test
    void theStrongestScaleThatBreaksNothingIsUsed() {
        BentWorld bent = WorldBender.bend(GRAPH, WORLD, PLAYER_SEED, TEARING.withScales(List.of(1.0, 0.0)), THREADS);

        assertEquals(0.0, bent.scale());
        assertTrue(bent.passes());
        assertEquals(1, bent.strongerScalesRejected().size());
        assertTrue(bent.strongerScalesRejected().get(0).startsWith("scale 1.0: "), bent.strongerScalesRejected().toString());
    }

    @Test
    void aTearingBendBreaksTheWorld() {
        assertFalse(WorldBender.attempt(GRAPH, WORLD, PLAYER_SEED, 1.0, TEARING, THREADS).passes());
    }

    @Test
    void whenNoScalePassesLoadingStopsNamingTheSeedAndEachScale() {
        WarpSettings settings = TEARING.withScales(List.of(1.0, 0.75));

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> WorldBender.bend(GRAPH, WORLD, PLAYER_SEED, settings, THREADS));

        assertTrue(error.getMessage().startsWith("seed " + PLAYER_SEED), error.getMessage());
        assertTrue(error.getMessage().contains("scale 1.0: ") && error.getMessage().contains("scale 0.75: "), error.getMessage());
    }

    @Test
    void aFailureWhileShapingNamesTheSeedWorldAndScale() {
        WarpSettings settings = new WarpSettings(8, 40, 1_200, 0.8, 2, 10, CORNERS_TOO_FAR, List.of(1.0));

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> WorldBender.bend(GRAPH, WORLD, PLAYER_SEED, settings, THREADS));

        assertTrue(error.getMessage().startsWith("seed " + PLAYER_SEED + ", world ") && error.getMessage().contains("scale 1.0: "), error.getMessage());
    }

    @Test
    void theWorldSettingKeepsThisWorldLegal() {
        BentWorld bent = WorldBender.attempt(GRAPH, WORLD, PLAYER_SEED, 1.0, WarpSettings.WORLD, THREADS);

        assertTrue(bent.passes(), bent.violations().toString());
    }

    /** The pin is checked by every test run, each its own Java process: a per-run difference would break it. */
    @Test
    void theWorldSettingShapesThisWorldAsPinned() {
        assertEquals(PINNED_FINGERPRINT, WorldBender.attempt(GRAPH, WORLD, PLAYER_SEED, 1.0, WarpSettings.WORLD, THREADS).map().raster().fingerprint());
    }

    @Test
    void theSameSeedGivesTheSameShapedWorldOnAnyThreadCount() {
        String first = WorldBender.attempt(GRAPH, WORLD, PLAYER_SEED, 1.0, WarpSettings.WORLD, 1).map().raster().fingerprint();

        assertEquals(first, WorldBender.attempt(GRAPH, WORLD, PLAYER_SEED, 1.0, WarpSettings.WORLD, THREADS).map().raster().fingerprint());
    }
}
