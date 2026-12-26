package biomegraph.warp;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;

class RasterRegionsTest {

    private static final int RADIUS = 1;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final int SEA_CELL = LATTICE.cellAt(1, 0);
    private static final int LAND_CELL = LATTICE.cellAt(0, 0);
    private static final int SIDE_QUARTS = 10;
    private static final int SQUARE_FROM = 4;
    private static final int SQUARE_QUARTS = 3;
    private static final LayoutRegions REGIONS = LayoutRegions.of(landAtTheCentre(), LATTICE);

    /** A square of land in a sea: 3 by 3 quarts, so 12 quart edges of border, counted for both. */
    @Test
    void borderEdgesCountEveryQuartEdgeToAnotherRegion() {
        RasterRegions regions = RasterRegions.of(RegionPieces.of(seaWithLandSquares(SQUARE_FROM), REGIONS));

        assertEquals(4 * SQUARE_QUARTS, regions.borderQuartEdges(REGIONS.regionOf(LAND_CELL)));
        assertEquals(4 * SQUARE_QUARTS, regions.borderQuartEdges(REGIONS.regionOf(SEA_CELL)));
    }

    @Test
    void samplesAndPiecesAreCountedPerRegion() {
        RasterRegions regions = RasterRegions.of(RegionPieces.of(seaWithLandSquares(0, SQUARE_FROM + 2), REGIONS));
        int land = REGIONS.regionOf(LAND_CELL);

        assertEquals(2 * SQUARE_QUARTS * SQUARE_QUARTS, regions.samples(land));
        assertEquals(2, regions.pieces(land));
        assertEquals(1, regions.pieces(REGIONS.regionOf(SEA_CELL)));
    }

    /** Land squares of 3 by 3 quarts, each starting {@code from} quarts east and south of the corner. */
    private static CellRaster seaWithLandSquares(int... from) {
        int[] cells = new int[SIDE_QUARTS * SIDE_QUARTS];
        boolean[] insideMap = new boolean[cells.length];
        Arrays.fill(cells, SEA_CELL);
        Arrays.fill(insideMap, true);
        for (int start : from) {
            paintSquare(cells, start);
        }
        return new CellRaster(0, 0, SIDE_QUARTS, SIDE_QUARTS, cells, insideMap);
    }

    private static void paintSquare(int[] cells, int start) {
        for (int row = start; row < start + SQUARE_QUARTS; row++) {
            Arrays.fill(cells, row * SIDE_QUARTS + start, row * SIDE_QUARTS + start + SQUARE_QUARTS, LAND_CELL);
        }
    }

    private static WorldLayout landAtTheCentre() {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), SEA));
        biomes.set(LAND_CELL, LAND);
        return new WorldLayout(RADIUS, biomes);
    }
}
