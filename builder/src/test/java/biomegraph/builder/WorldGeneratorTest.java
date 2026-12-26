package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import biomegraph.layout.LayoutValidator;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.TurnedLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class WorldGeneratorTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final long ANY_SEED = 4;
    private static final int PLAYER_SEEDS = 8;
    /** Enough seeds that each of the three library worlds is picked by several. */
    private static final int START_SEEDS = 60;
    private static final int ONE_TURN = 1;
    private static final int MIRRORED_TURN = 7;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final List<WorldLayout> LIBRARY = List.of(WORLD, TurnedLayouts.turned(WORLD, ONE_TURN), TurnedLayouts.turned(WORLD, MIRRORED_TURN));
    private static final HexGraph GRAPH = HexGraph.of(WitnessGraphs.loose(WORLD, WORLD_SEED));
    private static final long CHAIN_MOVES_PER_HEX = 2_000;
    private static final int SWAPS_PER_STEP = 2;
    private static final int DISC_RADIUS = 3;
    private static final long STEP_REHEAT_MOVES_PER_HEX = 100;
    private static final int STEP_REHEATS = 2;
    private static final VarietySettings SMALL_CHAIN = new VarietySettings(CHAIN_MOVES_PER_HEX, SWAPS_PER_STEP, DISC_RADIUS,
        new BuildSettings(0, BuildSettings.END_TEMPERATURE, STEP_REHEAT_MOVES_PER_HEX, List.of(0.5, 1.0), STEP_REHEATS));
    /** No step fits, so the world is the library world the seed picked. */
    private static final VarietySettings NO_CHAIN = new VarietySettings(0, SWAPS_PER_STEP, DISC_RADIUS, SMALL_CHAIN.stepRepair());

    @Test
    void theLibraryWorldsAreValid() {
        for (WorldLayout libraryWorld : LIBRARY) {
            assertEquals(List.of(), LayoutValidator.violations(GRAPH, libraryWorld));
        }
    }

    @Test
    void everyPlayerSeedGivesAValidWorld() {
        WorldGenerator generator = new WorldGenerator(SMALL_CHAIN);

        for (long seed = 0; seed < PLAYER_SEEDS; seed++) {
            GeneratedWorld world = generator.generate(GRAPH, LIBRARY, seed);

            assertEquals(List.of(), LayoutValidator.violations(GRAPH, world.layout()), "seed " + seed);
        }
    }

    @Test
    void theSameSeedGivesTheSameWorld() {
        WorldGenerator generator = new WorldGenerator(SMALL_CHAIN);

        assertEquals(generator.generate(GRAPH, LIBRARY, ANY_SEED), generator.generate(GRAPH, LIBRARY, ANY_SEED));
    }

    @Test
    void seedsStartFromEveryLibraryWorld() {
        WorldGenerator generator = new WorldGenerator(NO_CHAIN);
        Set<Integer> starts = new HashSet<>();

        for (long seed = 0; seed < START_SEEDS; seed++) {
            GeneratedWorld world = generator.generate(GRAPH, LIBRARY, seed);
            assertEquals(LIBRARY.get(world.startIndex()), world.layout(), "seed " + seed);
            starts.add(world.startIndex());
        }

        assertEquals(IntStream.range(0, LIBRARY.size()).boxed().collect(Collectors.toSet()), starts);
    }

    @Test
    void differentSeedsGiveDifferentWorlds() {
        WorldGenerator generator = new WorldGenerator(SMALL_CHAIN);
        Set<WorldLayout> worlds = new HashSet<>();

        for (long seed = 0; seed < PLAYER_SEEDS; seed++) {
            worlds.add(generator.generate(GRAPH, LIBRARY, seed).layout());
        }

        assertTrue(worlds.size() > PLAYER_SEEDS / 2, worlds.size() + " distinct worlds from " + PLAYER_SEEDS + " seeds");
    }

    @Test
    void aGraphWithNoLibraryWorldIsRejected() {
        WorldGenerator generator = new WorldGenerator(SMALL_CHAIN);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> generator.generate(GRAPH, List.of(), ANY_SEED));

        assertTrue(error.getMessage().contains("not shippable"), error.getMessage());
    }

    @Test
    void libraryWorldsOfDifferentRadiiAreRejected() {
        WorldLayout smaller = RandomLayouts.grow(RADIUS - 1, BIOMES, WORLD_SEED);
        WorldGenerator generator = new WorldGenerator(SMALL_CHAIN);

        assertThrows(IllegalArgumentException.class, () -> generator.generate(GRAPH, List.of(WORLD, smaller), ANY_SEED));
    }
}
