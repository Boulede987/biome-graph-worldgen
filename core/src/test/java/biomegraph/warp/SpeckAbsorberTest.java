package biomegraph.warp;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;

class SpeckAbsorberTest {

    private static final int RADIUS = 2;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final int CENTRE = LATTICE.cellAt(0, 0);
    private static final int EAST = LATTICE.cellAt(1, 0);
    private static final int WEST = LATTICE.cellAt(-1, 0);
    private static final int SPECK_QUARTS = 27;
    /** Land at the centre and to the east, hills to the west; sea everywhere else. */
    private static final LayoutRegions REGIONS = LayoutRegions.of(world(CENTRE, EAST), LATTICE);
    /** Two quarts inside the centre hex, far from its sides. */
    private static final EditableRaster.BlockTest SMALL_SPOT = (blockX, blockZ) -> blockX >= 0 && blockX < 8 && blockZ >= 0 && blockZ < 4;
    /** Seven by seven quarts around the centre. */
    private static final EditableRaster.BlockTest BIG_SPOT = (blockX, blockZ) -> Math.abs(blockX) < 14 && Math.abs(blockZ) < 14;
    private static final int SEA_CELL = LATTICE.cellAt(-2, 0);
    private static final int RIM_CELL = LATTICE.cellAt(2, 0);
    /** One quart in the middle of the centre hex... */
    private static final EditableRaster.BlockTest ONE_QUART = (blockX, blockZ) -> blockX >= 0 && blockX < 4 && blockZ >= 0 && blockZ < 4;
    /** ...and the eight quarts around it. */
    private static final EditableRaster.BlockTest RING_AROUND_IT = (blockX, blockZ) -> blockX >= -4 && blockX < 8 && blockZ >= -4 && blockZ < 8
        && !ONE_QUART.test(blockX, blockZ);
    /** Quart centres: a column on the side between the centre and east hexes, and the columns left and right of it. */
    private static final int SIDE_COLUMN_BLOCKS = 50;
    private static final int QUART = CellRaster.QUART_BLOCKS;

    @Test
    void aSmallPieceCutOffItsRegionJoinsTheCellAroundIt() {
        CellRaster speckled = EditableRaster.unbent(MAPPING).paint(SMALL_SPOT, SEA_CELL).build();

        CellRaster cleaned = SpeckAbsorber.absorb(speckled, REGIONS, SPECK_QUARTS).raster();

        assertEquals(CENTRE, cleaned.cellAt(2, 2));
    }

    @Test
    void aPieceOfAtLeastTheSpeckSizeStays() {
        CellRaster spotted = EditableRaster.unbent(MAPPING).paint(BIG_SPOT, SEA_CELL).build();

        CellRaster cleaned = SpeckAbsorber.absorb(spotted, REGIONS, SPECK_QUARTS).raster();

        assertEquals(SEA_CELL, cleaned.cellAt(2, 2));
    }

    /** The region's largest piece is never a speck, however small: losing a region is the check's to report. */
    @Test
    void aRegionsOnlyPieceStays() {
        CellRaster tiny = EditableRaster.unbent(MAPPING).replace(CENTRE, SEA_CELL).replace(EAST, SEA_CELL).paint(SMALL_SPOT, CENTRE).build();

        CellRaster cleaned = SpeckAbsorber.absorb(tiny, REGIONS, SPECK_QUARTS).raster();

        assertEquals(CENTRE, cleaned.cellAt(2, 2));
    }

    /** The ring is absorbed first; the quart then joins what the ring joined, never the ring's old cell. */
    @Test
    void aSpeckSurroundedByASpeckJoinsWhatThatOneJoins() {
        CellRaster nested = EditableRaster.unbent(MAPPING).paint(RING_AROUND_IT, WEST).paint(ONE_QUART, SEA_CELL).build();

        CellRaster cleaned = SpeckAbsorber.absorb(nested, REGIONS, SPECK_QUARTS).raster();

        assertEquals(CENTRE, cleaned.cellAt(2, 2));
        assertEquals(CENTRE, cleaned.cellAt(-2, -2));
    }

    @Test
    void aSpeckOfTheBorderInsideTheMapJoinsTheMap() {
        CellRaster speckled = EditableRaster.unbent(MAPPING).paintBeyond(SMALL_SPOT, RIM_CELL).build();

        CellRaster cleaned = SpeckAbsorber.absorb(speckled, REGIONS, SPECK_QUARTS).raster();

        assertEquals(CENTRE, cleaned.cellAt(2, 2));
        assertTrue(cleaned.isInsideMap(sampleOf(cleaned, 2, 2)));
    }

    /**
     * A two-quart speck on the side between the centre and east hexes, read three times by each: the
     * east hex is met first, the centre hex has the lower index.
     */
    @Test
    void aTieGoesToTheLowerCell() {
        CellRaster tied = EditableRaster.unbent(MAPPING)
            .paint(quartsAt(SIDE_COLUMN_BLOCKS - QUART, 2, 6), CENTRE).paint(quartsAt(SIDE_COLUMN_BLOCKS, -2), CENTRE)
            .paint(quartsAt(SIDE_COLUMN_BLOCKS + QUART, 2, 6), EAST).paint(quartsAt(SIDE_COLUMN_BLOCKS, 10), EAST)
            .paint(quartsAt(SIDE_COLUMN_BLOCKS, 2, 6), SEA_CELL).build();

        CellRaster cleaned = SpeckAbsorber.absorb(tied, REGIONS, SPECK_QUARTS).raster();

        assertTrue(CENTRE < EAST);
        assertEquals(CENTRE, cleaned.cellAt(SIDE_COLUMN_BLOCKS, 2));
    }

    @Test
    void aCleanRasterIsUnchanged() {
        CellRaster clean = EditableRaster.unbent(MAPPING).build();

        assertEquals(clean.fingerprint(), SpeckAbsorber.absorb(clean, REGIONS, SPECK_QUARTS).raster().fingerprint());
    }

    /** The quarts centred on (centreX, z) for each listed z. */
    private static EditableRaster.BlockTest quartsAt(int centreX, int... centresZ) {
        return (blockX, blockZ) -> blockX == centreX && Arrays.stream(centresZ).anyMatch(centreZ -> centreZ == blockZ);
    }

    private static int sampleOf(CellRaster raster, int blockX, int blockZ) {
        return raster.sample(CellRaster.quartOf(blockX) - raster.minQuartX(), CellRaster.quartOf(blockZ) - raster.minQuartZ());
    }

    private static WorldLayout world(int... landCells) {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), SEA));
        for (int cell : landCells) {
            biomes.set(cell, LAND);
        }
        biomes.set(WEST, HILLS);
        return new WorldLayout(RADIUS, biomes);
    }
}
