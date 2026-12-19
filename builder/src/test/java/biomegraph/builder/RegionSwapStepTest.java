package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;
import java.util.TreeSet;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WorldLayout;

class RegionSwapStepTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final long ANY_SEED = 5;
    private static final int ONE_SWAP = 1;
    private static final int SWAPS = 3;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);

    @Test
    void theSameSeedSwapsTheSameRegions() {
        RegionSwapStep step = new RegionSwapStep(SWAPS);

        WorldLayout first = step.apply(WORLD, new SplittableRandom(ANY_SEED));
        WorldLayout second = step.apply(WORLD, new SplittableRandom(ANY_SEED));

        assertEquals(first, second);
        assertNotEquals(WORLD, first);
    }

    @Test
    void severalSwapsAreOneSwapRepeatedOnOneRandomStream() {
        SplittableRandom random = new SplittableRandom(ANY_SEED);
        WorldLayout repeated = WORLD;

        for (int swap = 0; swap < SWAPS; swap++) {
            repeated = new RegionSwapStep(ONE_SWAP).apply(repeated, random);
        }

        assertEquals(new RegionSwapStep(SWAPS).apply(WORLD, new SplittableRandom(ANY_SEED)), repeated);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9})
    void oneSwapTradesTheBiomesOfExactlyTwoRegions(long seed) {
        LayoutRegions regions = LayoutRegions.of(WORLD, LATTICE);

        WorldLayout swapped = new RegionSwapStep(ONE_SWAP).apply(WORLD, new SplittableRandom(seed));

        List<Integer> changedCells = IntStream.range(0, LATTICE.cellCount()).filter(cell -> !biomeOf(WORLD, cell).equals(biomeOf(swapped, cell)))
            .boxed().toList();
        TreeSet<Integer> changedRegions = new TreeSet<>(changedCells.stream().map(regions::regionOf).toList());
        assertEquals(2, changedRegions.size(), "seed " + seed + " changed regions " + changedRegions);
        assertWholeRegionTakesTheOthersBiome(regions, swapped, changedRegions.first(), changedRegions.last());
        assertWholeRegionTakesTheOthersBiome(regions, swapped, changedRegions.last(), changedRegions.first());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void aSwapStepNeedsAtLeastOneSwap(int swaps) {
        assertThrows(IllegalArgumentException.class, () -> new RegionSwapStep(swaps));
    }

    @Test
    void aWorldOfOneBiomeIsRejected() {
        WorldLayout allSea = new WorldLayout(RADIUS, Collections.nCopies(LATTICE.cellCount(), TinyGraphs.SEA));

        assertThrows(IllegalArgumentException.class, () -> new RegionSwapStep(ONE_SWAP).apply(allSea, new SplittableRandom(ANY_SEED)));
    }

    private static void assertWholeRegionTakesTheOthersBiome(LayoutRegions regions, WorldLayout swapped, int region, int otherRegion) {
        BiomeId otherBiome = biomeOf(WORLD, firstCellOf(regions, otherRegion));
        for (int cell = 0; cell < LATTICE.cellCount(); cell++) {
            if (regions.regionOf(cell) == region) {
                assertEquals(otherBiome, biomeOf(swapped, cell), "cell " + cell + " of region " + region);
            }
        }
    }

    private static int firstCellOf(LayoutRegions regions, int region) {
        return IntStream.range(0, LATTICE.cellCount()).filter(cell -> regions.regionOf(cell) == region).findFirst().orElseThrow();
    }

    private static BiomeId biomeOf(WorldLayout world, int cell) {
        return world.biomeByCell().get(cell);
    }
}
