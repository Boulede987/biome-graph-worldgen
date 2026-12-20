package biomegraph.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WitnessGraphs;
import biomegraph.layout.WorldLayout;

class GraphEditsTest {

    private static final int RADIUS = 8;
    private static final int BIOMES = 8;
    private static final long WORLD_SEED = 2;
    private static final WorldLayout WORLD = RandomLayouts.grow(RADIUS, BIOMES, WORLD_SEED);
    private static final BiomeGraph GRAPH = WitnessGraphs.loose(WORLD, WORLD_SEED);
    private static final int EDIT_SEEDS = 40;
    private static final int CHANGES = 3;
    private static final int ONE_CHANGE = 1;
    private static final long ANY_SEED = 1;

    @Test
    void forbiddingAPairRemovesOneTheWorldUses() {
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.FORBID_USED_PAIR, 1);

        Set<AllowedPair> removed = new HashSet<>(GRAPH.allowedPairs());
        removed.removeAll(edited.allowedPairs());
        Set<AllowedPair> added = new HashSet<>(edited.allowedPairs());
        added.removeAll(GRAPH.allowedPairs());
        assertEquals(1, removed.size());
        assertTrue(added.isEmpty(), "pairs added: " + added);
        AllowedPair pair = removed.iterator().next();
        assertTrue(GraphEdits.usedPairs(WORLD).contains(pair), pair + " is not used by the world");
    }

    @Test
    void narrowingASizeShrinksOneWidthRange() {
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.NARROW_SIZE, 1);

        long changed = GRAPH.biomes().stream().filter(node -> narrower(node.width(), edited.node(node.id()).width())).count();
        assertEquals(1, changed);
    }

    @Test
    void tighteningAShapeLowersOneCompactRatio() {
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.TIGHTEN_SHAPE, 1);

        long changed = GRAPH.biomes().stream()
            .filter(node -> node.shape() instanceof CompactShape before && edited.node(node.id()).shape() instanceof CompactShape after
                && after.maxPerimeterRatio() < before.maxPerimeterRatio())
            .count();
        assertEquals(1, changed);
    }

    @Test
    void addingABiomeCopiesTheRulesNeighboursAndBorderOfAnExistingOne() {
        BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.ADD_BIOME, ANY_SEED);

        assertEquals(GRAPH.biomes().size() + 1, edited.biomes().size());
        BiomeNode added = edited.biomes().stream().filter(node -> !GRAPH.biomes().contains(node)).findFirst().orElseThrow();
        BiomeNode model = GRAPH.biomes().stream().filter(node -> sameRules(node, added) && sameNeighbours(node, added, edited)).findFirst()
            .orElseThrow(() -> new AssertionError(added.id() + " copies no biome's rules and neighbours"));
        assertEquals(GRAPH.borderNeighbours().contains(model.id()), edited.borderNeighbours().contains(added.id()));
    }

    @Test
    void removingABiomeDropsItsPairsBorderEntryAndRequirementAlternatives() {
        for (long seed = 0; seed < EDIT_SEEDS; seed++) {
            BiomeGraph edited = GraphEdits.apply(GRAPH, WORLD, GraphEdits.Kind.REMOVE_BIOME, seed);

            BiomeId removed = onlyRemovedBiome(edited);
            assertTrue(WORLD.biomeByCell().contains(removed), "seed " + seed + " removed " + removed + ", which the world does not use");
            assertTrue(edited.allowedPairs().stream().noneMatch(pair -> pair.first().equals(removed) || pair.second().equals(removed)), "seed " + seed);
            assertFalse(edited.borderNeighbours().contains(removed), "seed " + seed);
            assertTrue(edited.biomes().stream().flatMap(node -> node.requirements().stream()).allMatch(requirement -> !requirement.alternatives().isEmpty()
                && !requirement.alternatives().contains(removed)), "seed " + seed);
        }
    }

    @Test
    void randomEditsNeverRemoveABiome() {
        for (long seed = 0; seed < EDIT_SEEDS; seed++) {
            BiomeGraph edited = GraphEdits.random(GRAPH, WORLD, CHANGES, seed);

            assertTrue(edited.biomes().stream().map(BiomeNode::id).toList().containsAll(GRAPH.biomes().stream().map(BiomeNode::id).toList()),
                "seed " + seed);
        }
    }

    @Test
    void forbiddingAPairFailsWhenTheWorldUsesNoAllowedPair() {
        BiomeGraph noPairUsed = removeUsedPairs(GRAPH);

        assertThrows(IllegalArgumentException.class, () -> GraphEdits.apply(noPairUsed, WORLD, GraphEdits.Kind.FORBID_USED_PAIR, ANY_SEED));
    }

    @Test
    void narrowingFailsWhenEveryWidthIsASingleValue() {
        BiomeGraph fixedWidths = mapNodes(GRAPH, node -> new BiomeNode(node.id(), new WidthRange(node.width().minBlocks(), node.width().minBlocks()),
            node.maxWidthBlocks(), node.shape(), node.requirements()));

        assertThrows(IllegalArgumentException.class, () -> GraphEdits.apply(fixedWidths, WORLD, GraphEdits.Kind.NARROW_SIZE, ANY_SEED));
    }

    @Test
    void tighteningFailsWhenNoCompactShapeCanTighten() {
        BiomeGraph tightest = mapNodes(GRAPH, node -> new BiomeNode(node.id(), node.width(), node.maxWidthBlocks(),
            new CompactShape(ShapeProfile.MINIMUM_RATIO), node.requirements()));

        assertThrows(IllegalArgumentException.class, () -> GraphEdits.apply(tightest, WORLD, GraphEdits.Kind.TIGHTEN_SHAPE, ANY_SEED));
    }

    @Test
    void randomEditsReachEveryKindButBiomeRemoval() {
        Set<GraphEdits.Kind> seen = EnumSet.noneOf(GraphEdits.Kind.class);
        for (long seed = 0; seed < EDIT_SEEDS; seed++) {
            seen.add(kindOf(GraphEdits.random(GRAPH, WORLD, ONE_CHANGE, seed)));
        }

        assertEquals(EnumSet.complementOf(EnumSet.of(GraphEdits.Kind.REMOVE_BIOME)), seen);
    }

    @Test
    void theSameSeedGivesTheSameEdits() {
        for (long seed = 0; seed < EDIT_SEEDS; seed++) {
            assertEquals(GraphEdits.random(GRAPH, WORLD, CHANGES, seed), GraphEdits.random(GRAPH, WORLD, CHANGES, seed), "seed " + seed);
        }
    }

    @Test
    void randomEditsChangeTheGraph() {
        for (long seed = 0; seed < EDIT_SEEDS; seed++) {
            assertNotEquals(GRAPH, GraphEdits.random(GRAPH, WORLD, ONE_CHANGE, seed), "seed " + seed);
        }
    }

    private static GraphEdits.Kind kindOf(BiomeGraph edited) {
        if (edited.biomes().size() > GRAPH.biomes().size()) {
            return GraphEdits.Kind.ADD_BIOME;
        }
        if (edited.allowedPairs().size() < GRAPH.allowedPairs().size()) {
            return GraphEdits.Kind.FORBID_USED_PAIR;
        }
        boolean widthChanged = GRAPH.biomes().stream().anyMatch(node -> !node.width().equals(edited.node(node.id()).width()));
        return widthChanged ? GraphEdits.Kind.NARROW_SIZE : GraphEdits.Kind.TIGHTEN_SHAPE;
    }

    private static boolean sameRules(BiomeNode model, BiomeNode copy) {
        return model.width().equals(copy.width()) && model.shape().equals(copy.shape()) && model.requirements().equals(copy.requirements());
    }

    private static boolean sameNeighbours(BiomeNode model, BiomeNode copy, BiomeGraph edited) {
        Set<BiomeId> modelNeighbours = new TreeSet<>(GRAPH.allowedNeighbours(model.id()));
        Set<BiomeId> copyNeighbours = new TreeSet<>(edited.allowedNeighbours(copy.id()));
        return modelNeighbours.equals(copyNeighbours);
    }

    private static BiomeGraph removeUsedPairs(BiomeGraph graph) {
        Set<AllowedPair> used = new HashSet<>(GraphEdits.usedPairs(WORLD));
        List<AllowedPair> kept = graph.allowedPairs().stream()
            .filter(pair -> !used.contains(new AllowedPair(pair.first(), pair.second(), OptionalInt.empty()))).toList();
        return new BiomeGraph(graph.biomes(), kept, graph.borderNeighbours());
    }

    private static BiomeGraph mapNodes(BiomeGraph graph, UnaryOperator<BiomeNode> change) {
        return new BiomeGraph(graph.biomes().stream().map(change).toList(), graph.allowedPairs(), graph.borderNeighbours());
    }

    private static boolean narrower(WidthRange before, WidthRange after) {
        return after.minBlocks() > before.minBlocks() || after.maxBlocks() < before.maxBlocks();
    }

    private static BiomeId onlyRemovedBiome(BiomeGraph edited) {
        List<BiomeId> removed = GRAPH.biomes().stream().map(BiomeNode::id)
            .filter(id -> edited.biomes().stream().noneMatch(node -> node.id().equals(id))).toList();
        assertEquals(1, removed.size(), "removed " + removed);
        return removed.get(0);
    }
}
