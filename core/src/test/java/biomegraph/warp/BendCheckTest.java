package biomegraph.warp;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class BendCheckTest {

    private static final int RADIUS = 2;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final HexBlockMapping MAPPING = HexBlockMapping.standard(RADIUS);
    private static final int MIN_BLOCKS = 100;
    private static final int MAX_BLOCKS = 1_000;
    private static final int CENTRE = LATTICE.cellAt(0, 0);
    private static final int EAST = LATTICE.cellAt(1, 0);
    private static final int WEST = LATTICE.cellAt(-1, 0);
    private static final int SOUTH_EAST = LATTICE.cellAt(0, 1);
    private static final int CUT_HALF_WIDTH_BLOCKS = 8;
    private static final int STRIP_HALF_WIDTH_BLOCKS = 6;
    private static final HexGraph LAND_AND_SEA = HexGraph.of(graph().graph());
    /** From the quart column on the east hex's east side, so no sea quart is left between hex and bulge. */
    private static final int BULGE_WEST_BLOCKS = 148;
    /** 6 by 6 quarts, 576 square blocks: past 5% of a hexagon (433), within the grid's allowance on top. */
    private static final int SMALL_BULGE_BLOCKS = 24;
    /** 9 by 8 quarts, 1,152 square blocks: past the allowance too. */
    private static final int LARGE_BULGE_BLOCKS = 36;

    @Test
    void anUnbentWorldBreaksNothing() {
        WorldLayout world = world(LAND, CENTRE, EAST);

        assertEquals(List.of(), check(LAND_AND_SEA, world, EditableRaster.unbent(MAPPING).build()));
    }

    @Test
    void aRegionOnNoQuartIsLost() {
        WorldLayout world = world(LAND, CENTRE, EAST);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(CENTRE, SOUTH_EAST).replace(EAST, SOUTH_EAST).build();

        assertBreaks(LAND_AND_SEA, world, raster, BendRule.LOST, LAND);
    }

    @Test
    void aRegionCutInTwoIsSplit() {
        WorldLayout world = world(LAND, WEST, CENTRE, EAST);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(CENTRE, (blockX, blockZ) -> Math.abs(blockX) < CUT_HALF_WIDTH_BLOCKS, SOUTH_EAST).build();

        assertBreaks(LAND_AND_SEA, world, raster, BendRule.SPLIT, LAND);
    }

    @Test
    void twoRegionsOfOneBiomeThatTouchAreJoined() {
        WorldLayout world = world(LAND, WEST, EAST);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(CENTRE, EAST).build();

        assertBreaks(LAND_AND_SEA, world, raster, BendRule.JOINED, LAND);
    }

    @Test
    void biomesThatMayNotTouchMustNotTouch() {
        WorldLayout world = with(world(LAND, EAST), HILLS, WEST);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(CENTRE, EAST).build();

        assertBreaks(HexGraph.of(graph().graph()), world, raster, BendRule.FORBIDDEN_CONTACT, LAND);
    }

    @Test
    void aBiomeNotAllowedAtTheBorderMustNotReachIt() {
        WorldLayout world = world(LAND, EAST);
        CellRaster raster = EditableRaster.unbent(MAPPING)
            .paint((blockX, blockZ) -> blockX > MAPPING.centreOf(EAST).blockX() && Math.abs(blockZ) < STRIP_HALF_WIDTH_BLOCKS, EAST).build();

        assertBreaks(LAND_AND_SEA, world, raster, BendRule.FORBIDDEN_CONTACT, LAND);
    }

    @Test
    void anAreaChangedByMoreThanTheToleranceIsReported() {
        WorldLayout world = world(LAND, CENTRE, EAST);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(SOUTH_EAST, EAST).build();

        assertBreaks(LAND_AND_SEA, world, raster, BendRule.AREA, LAND);
    }

    /** The wavy border's grid rounding is allowed on top of 5% of a hexagon. */
    @Test
    void anAreaChangeWithinTheGridAllowancePasses() {
        WorldLayout world = world(LAND, CENTRE, EAST);

        assertEquals(List.of(), check(LAND_AND_SEA, world, withBulge(SMALL_BULGE_BLOCKS)));
    }

    @Test
    void anAreaChangeBeyondTheGridAllowanceIsReported() {
        WorldLayout world = world(LAND, CENTRE, EAST);

        assertBreaks(LAND_AND_SEA, world, withBulge(LARGE_BULGE_BLOCKS), BendRule.AREA, LAND);
    }

    @Test
    void aRequiredContactThatDisappearsIsReported() {
        HexGraph landNeedsHills = HexGraph.of(new TinyGraphs().biome(SEA, MIN_BLOCKS, MAX_BLOCKS)
            .biome(LAND, MIN_BLOCKS, MAX_BLOCKS, TinyGraphs.LOOSE, new Requirement(List.of(HILLS))).biome(HILLS, MIN_BLOCKS, MAX_BLOCKS)
            .pair(SEA, LAND).pair(SEA, HILLS).pair(LAND, HILLS).border(SEA).graph());
        WorldLayout world = with(world(LAND, EAST), HILLS, CENTRE);
        CellRaster raster = EditableRaster.unbent(MAPPING).replace(CENTRE, SOUTH_EAST).build();

        assertBreaks(landNeedsHills, world, raster, BendRule.REQUIRED_CONTACT, LAND);
    }

    private static void assertBreaks(HexGraph graph, WorldLayout world, CellRaster raster, BendRule rule, BiomeId biome) {
        List<BendViolation> violations = check(graph, world, raster);

        assertTrue(violations.stream().anyMatch(violation -> violation.rule() == rule && names(violation, biome)), violations.toString());
    }

    private static List<BendViolation> check(HexGraph graph, WorldLayout world, CellRaster raster) {
        LayoutRegions regions = LayoutRegions.of(world, LATTICE);
        return BendCheck.violations(graph, world, regions, MAPPING, RegionPieces.of(raster, regions));
    }

    /** The east hex grown by a square of {@code sideBlocks} into the sea east of it. */
    private static CellRaster withBulge(int sideBlocks) {
        return EditableRaster.unbent(MAPPING).paint((blockX, blockZ) -> blockX >= BULGE_WEST_BLOCKS && blockX < BULGE_WEST_BLOCKS + sideBlocks
            && Math.abs(blockZ) < sideBlocks / 2, EAST).build();
    }

    /** A contact is reported under either of its biomes. */
    private static boolean names(BendViolation violation, BiomeId biome) {
        return violation.biome().equals(biome) || violation.detail().contains(biome.toString());
    }

    private static TinyGraphs graph() {
        return new TinyGraphs().biome(SEA, MIN_BLOCKS, MAX_BLOCKS).biome(LAND, MIN_BLOCKS, MAX_BLOCKS).biome(HILLS, MIN_BLOCKS, MAX_BLOCKS)
            .pair(SEA, LAND).pair(SEA, HILLS).border(SEA);
    }

    /** Sea everywhere but the given cells. */
    private static WorldLayout world(BiomeId biome, int... cells) {
        return with(new WorldLayout(RADIUS, Collections.nCopies(LATTICE.cellCount(), SEA)), biome, cells);
    }

    private static WorldLayout with(WorldLayout world, BiomeId biome, int... cells) {
        List<BiomeId> biomes = new ArrayList<>(world.biomeByCell());
        for (int cell : cells) {
            biomes.set(cell, biome);
        }
        return new WorldLayout(RADIUS, biomes);
    }
}
