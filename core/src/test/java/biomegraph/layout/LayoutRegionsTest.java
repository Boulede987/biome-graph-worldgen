package biomegraph.layout;

import static biomegraph.layout.SmallWorlds.FIRST;
import static biomegraph.layout.SmallWorlds.SECOND;
import static biomegraph.layout.SmallWorlds.THIRD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import biomegraph.hex.HexLattice;

class LayoutRegionsTest {

    private static final int RADIUS = 6;
    private static final int BIOMES = 5;
    private static final long ANY_SEED = 3;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, ANY_SEED);
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    /** Ring: first, second, second, first, second, second around a third centre. */
    private static final WorldLayout SPLIT = SmallWorlds.of(THIRD, FIRST, SECOND, SECOND, FIRST, SECOND, SECOND);
    private static final int SPLIT_REGIONS = 5;
    private static final int OPPOSITE_FIRST = 3;

    @Test
    void neighboursShareARegionExactlyWhenTheyShareABiome() {
        LayoutRegions regions = LayoutRegions.of(WORLD, LATTICE);

        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            assertSameRegionExactlyWhenSameBiome(regions, cell);
        }
    }

    @Test
    void twoSeparatePatchesOfOneBiomeAreTwoRegions() {
        LayoutRegions regions = LayoutRegions.of(SPLIT, SmallWorlds.LATTICE);

        assertEquals(SPLIT_REGIONS, regions.regionCount());
        assertNotEquals(regions.regionOf(SmallWorlds.ringCell(0)), regions.regionOf(SmallWorlds.ringCell(OPPOSITE_FIRST)));
    }

    @Test
    void aWorldOfOneBiomeIsOneRegion() {
        WorldLayout oneBiome = SmallWorlds.of(FIRST, SmallWorlds.ringOf(FIRST));

        LayoutRegions regions = LayoutRegions.of(oneBiome, SmallWorlds.LATTICE);

        assertEquals(1, regions.regionCount());
    }

    @Test
    void regionsAreNumberedInTheOrderOfTheirFirstCell() {
        LayoutRegions regions = LayoutRegions.of(WORLD, LATTICE);

        int nextNew = 0;
        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            int region = regions.regionOf(cell);
            assertTrue(region <= nextNew, "cell " + cell + " opens region " + region + " before region " + nextNew);
            nextNew = Math.max(nextNew, region + 1);
        }
        assertEquals(regions.regionCount(), nextNew, "region numbers are not contiguous");
    }

    @Test
    void aLatticeOfAnotherSizeIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutRegions.of(WORLD, HexLattice.of(RADIUS + 1)));

        assertTrue(error.getMessage().contains(Integer.toString(LATTICE.cellCount())), error.getMessage());
    }

    private static void assertSameRegionExactlyWhenSameBiome(LayoutRegions regions, int cell) {
        for (int neighbour : LATTICE.neighbours(cell)) {
            boolean sameBiome = WORLD.biomeByCell().get(cell).equals(WORLD.biomeByCell().get(neighbour));
            assertEquals(sameBiome, regions.regionOf(cell) == regions.regionOf(neighbour), "cells " + cell + " and " + neighbour);
        }
    }
}
