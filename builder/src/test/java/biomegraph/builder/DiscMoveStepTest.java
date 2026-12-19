package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WorldLayout;

class DiscMoveStepTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final long ANY_SEED = 5;
    private static final int DISC_RADIUS = 3;
    private static final int SEEDS = 20;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);

    @Test
    void theSameSeedMovesTheSameDisc() {
        DiscMoveStep step = new DiscMoveStep(DISC_RADIUS);

        assertEquals(step.apply(WORLD, new SplittableRandom(ANY_SEED)), step.apply(WORLD, new SplittableRandom(ANY_SEED)));
    }

    @Test
    void aMoveKeepsHowManyHexesEachBiomeHolds() {
        for (long seed = 0; seed < SEEDS; seed++) {
            WorldLayout moved = new DiscMoveStep(DISC_RADIUS).apply(WORLD, new SplittableRandom(seed));

            assertEquals(biomeCounts(WORLD), biomeCounts(moved), "seed " + seed);
        }
    }

    @Test
    void everyChangedHexLiesInOneDisc() {
        for (long seed = 0; seed < SEEDS; seed++) {
            WorldLayout moved = new DiscMoveStep(DISC_RADIUS).apply(WORLD, new SplittableRandom(seed));

            assertChangesFitOneDisc(changedCells(moved), seed);
        }
    }

    @Test
    void mostMovesChangeTheWorld() {
        long changing = LongStream.range(0, SEEDS)
            .filter(seed -> !new DiscMoveStep(DISC_RADIUS).apply(WORLD, new SplittableRandom(seed)).equals(WORLD)).count();

        assertTrue(changing > SEEDS / 2, changing + " of " + SEEDS + " moves changed the world");
    }

    @Test
    void aDiscAsLargeAsTheWorldTurnsTheWholeWorld() {
        WorldLayout moved = new DiscMoveStep(RADIUS).apply(WORLD, new SplittableRandom(ANY_SEED));

        assertEquals(biomeCounts(WORLD), biomeCounts(moved));
    }

    @Test
    void aDiscLargerThanTheWorldIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DiscMoveStep(RADIUS + 1).apply(WORLD, new SplittableRandom(ANY_SEED)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void aDiscNeedsARadius(int discRadius) {
        assertThrows(IllegalArgumentException.class, () -> new DiscMoveStep(discRadius));
    }

    private static List<Integer> changedCells(WorldLayout moved) {
        return IntStream.range(0, LATTICE.cellCount()).filter(cell -> !moved.biomeByCell().get(cell).equals(WORLD.biomeByCell().get(cell)))
            .boxed().toList();
    }

    /** Some cell of the map is within the disc radius of every changed hex. */
    private static void assertChangesFitOneDisc(List<Integer> changed, long seed) {
        boolean fits = IntStream.range(0, LATTICE.cellCount())
            .anyMatch(centre -> changed.stream().allMatch(cell -> LATTICE.distance(cell, centre) <= DISC_RADIUS));
        assertTrue(fits, "seed " + seed + ": changed hexes " + changed + " do not fit one radius-" + DISC_RADIUS + " disc");
    }

    private static Map<BiomeId, Long> biomeCounts(WorldLayout world) {
        return world.biomeByCell().stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }
}
