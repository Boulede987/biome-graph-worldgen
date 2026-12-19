package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.CancellationException;
import java.util.stream.LongStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.GraphEdits;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

class VarietyChainTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final long CHAIN_SEED = 3;
    private static final long EDIT_SEED = 3;
    private static final int CHAIN_SEEDS = 6;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final int HEX_COUNT = WORLD.biomeByCell().size();
    private static final HexGraph GRAPH = HexGraph.of(WitnessGraphs.loose(WORLD, WORLD_SEED));
    private static final long STEP_REHEAT_MOVES_PER_HEX = 100;
    private static final int STEP_REHEATS = 2;
    private static final BuildSettings STEP_REPAIR =
        new BuildSettings(0, BuildSettings.END_TEMPERATURE, STEP_REHEAT_MOVES_PER_HEX, List.of(0.5, 1.0), STEP_REHEATS);
    /** No move at all: a changed world is kept only if it is already valid. */
    private static final BuildSettings NO_REPAIR = new BuildSettings(0, BuildSettings.END_TEMPERATURE, 0, List.of(), 0);
    private static final long CHAIN_MOVES_PER_HEX = 3_000;
    private static final int SWAPS_PER_STEP = 2;
    private static final int DISC_RADIUS = 3;
    private static final VarietySettings SMALL_CHAIN = new VarietySettings(CHAIN_MOVES_PER_HEX, SWAPS_PER_STEP, DISC_RADIUS, STEP_REPAIR);
    private static final long FREE_STEPS = 5;
    private static final VarietySettings FREE_CHAIN = new VarietySettings(FREE_STEPS, SWAPS_PER_STEP, DISC_RADIUS, NO_REPAIR);
    private static final VarietyStep UNCHANGED = (world, random) -> world;
    /** Every hex one biome: the other biomes go missing, which no repair here can mend. */
    private static final VarietyStep FLOOD = (world, random) ->
        new WorldLayout(world.radius(), Collections.nCopies(world.biomeByCell().size(), world.biomeByCell().get(0)));

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6})
    void everyChainEndsOnAValidWorld(long seed) {
        ChainResult result = new VarietyChain(SMALL_CHAIN).run(GRAPH, WORLD, new SplittableRandom(seed));

        assertEquals(List.of(), LayoutValidator.violations(GRAPH, result.layout()));
    }

    @Test
    void chainsKeepSomeStepsDropOthersAndChangeTheWorld() {
        List<ChainResult> results = LongStream.rangeClosed(1, CHAIN_SEEDS)
            .mapToObj(seed -> new VarietyChain(SMALL_CHAIN).run(GRAPH, WORLD, new SplittableRandom(seed))).toList();

        assertTrue(results.stream().anyMatch(result -> result.keptSteps() > 0), results.toString());
        assertTrue(results.stream().anyMatch(result -> result.droppedSteps() > 0), results.toString());
        assertTrue(results.stream().anyMatch(result -> !result.layout().equals(WORLD)), "no chain changed the world");
    }

    @Test
    void theChainSpendsItsTotalUntilTheNextStepCouldOverrunIt() {
        ChainResult result = new VarietyChain(SMALL_CHAIN).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));

        long total = CHAIN_MOVES_PER_HEX * HEX_COUNT;
        long stepAtMost = SMALL_CHAIN.stepMovesAtMost(HEX_COUNT) + HEX_COUNT;
        assertTrue(result.movesMade() <= total, result.toString());
        assertTrue(result.movesMade() + stepAtMost > total, "room was left for another step: " + result);
        assertTrue(result.movesMade() >= (long) (result.keptSteps() + result.droppedSteps()) * HEX_COUNT, "a step was not charged its hexes");
    }

    @Test
    void stepsThatNeedNoRepairCostOneMovePerHexEach() {
        ChainResult result = new VarietyChain(FREE_CHAIN, List.of(UNCHANGED)).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));

        assertEquals(new ChainResult(WORLD, (int) FREE_STEPS, 0, FREE_STEPS * HEX_COUNT), result);
    }

    @Test
    void aStepRepairCannotMendIsDroppedAndTheWorldKept() {
        ChainResult result = new VarietyChain(FREE_CHAIN, List.of(FLOOD)).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));

        assertEquals(new ChainResult(WORLD, 0, (int) FREE_STEPS, FREE_STEPS * HEX_COUNT), result);
    }

    @Test
    void theSameSeedGivesTheSameWorld() {
        ChainResult first = new VarietyChain(SMALL_CHAIN).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));
        ChainResult second = new VarietyChain(SMALL_CHAIN).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));

        assertEquals(first, second);
        assertNotEquals(WORLD, first.layout());
    }

    @Test
    void aBudgetTooSmallForOneStepReturnsTheStart() {
        VarietySettings noRoom = new VarietySettings(1, SWAPS_PER_STEP, DISC_RADIUS, STEP_REPAIR);

        ChainResult result = new VarietyChain(noRoom).run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED));

        assertEquals(new ChainResult(WORLD, 0, 0, 0), result);
    }

    @Test
    void anInterruptedThreadStopsTheChainInsteadOfCuttingRepairsShort() {
        VarietyChain chain = new VarietyChain(SMALL_CHAIN);
        Thread.currentThread().interrupt();
        try {
            assertThrows(CancellationException.class, () -> chain.run(GRAPH, WORLD, new SplittableRandom(CHAIN_SEED)));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void anInvalidStartIsRejected() {
        BiomeGraph edited = GraphEdits.apply(WitnessGraphs.exact(WORLD), WORLD, GraphEdits.Kind.FORBID_USED_PAIR, EDIT_SEED);
        VarietyChain chain = new VarietyChain(SMALL_CHAIN);

        assertThrows(IllegalArgumentException.class, () -> chain.run(HexGraph.of(edited), WORLD, new SplittableRandom(CHAIN_SEED)));
    }

    @Test
    void aChainNeedsAtLeastOneKindOfStep() {
        assertThrows(IllegalArgumentException.class, () -> new VarietyChain(SMALL_CHAIN, List.of()));
    }
}
