package biomegraph.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SplittableRandom;
import java.util.TreeSet;

import biomegraph.hex.HexLattice;
import biomegraph.hex.HexUnits;
import biomegraph.layout.WorldLayout;

/**
 * Small edits of a graph that a library world satisfies, to measure repair after an edit. Random edits
 * are of the four RANDOM_KINDS; REMOVE_BIOME is applied by name. The same seed gives the same edits.
 */
public final class GraphEdits {

    public enum Kind { FORBID_USED_PAIR, NARROW_SIZE, TIGHTEN_SHAPE, ADD_BIOME, REMOVE_BIOME }

    /** Removal is left out: it needs the world to use two biomes, and a deletion trial applies it once on purpose before the random edits. */
    private static final List<Kind> RANDOM_KINDS = List.of(Kind.FORBID_USED_PAIR, Kind.NARROW_SIZE, Kind.TIGHTEN_SHAPE, Kind.ADD_BIOME);

    private static final double RATIO_STEP = 0.1;
    /** Ratios are kept on a grid of tenths, so repeated steps do not drift. */
    private static final double RATIO_GRID = 10;
    private static final String ADDED_NAMESPACE = "edit";

    private GraphEdits() {
    }

    public static BiomeGraph random(BiomeGraph graph, WorldLayout world, int changes, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        BiomeGraph edited = graph;
        for (int change = 0; change < changes; change++) {
            Kind kind = RANDOM_KINDS.get(random.nextInt(RANDOM_KINDS.size()));
            edited = apply(edited, world, kind, random.nextLong());
        }
        return edited;
    }

    public static BiomeGraph apply(BiomeGraph graph, WorldLayout world, Kind kind, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        return switch (kind) {
            case FORBID_USED_PAIR -> forbidUsedPair(graph, world, random);
            case NARROW_SIZE -> narrowSize(graph, random);
            case TIGHTEN_SHAPE -> tightenShape(graph, random);
            case ADD_BIOME -> addBiome(graph, random);
            case REMOVE_BIOME -> removeUsedBiome(graph, world, random);
        };
    }

    /** Allowed pairs of biomes that touch somewhere in the world. */
    public static List<AllowedPair> usedPairs(WorldLayout world) {
        HexLattice lattice = HexLattice.of(world.radius());
        TreeSet<AllowedPair> used = new TreeSet<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            BiomeId here = world.biomeByCell().get(cell);
            for (int neighbour : lattice.neighbours(cell)) {
                BiomeId there = world.biomeByCell().get(neighbour);
                if (!here.equals(there)) {
                    used.add(new AllowedPair(here, there, OptionalInt.empty()));
                }
            }
        }
        return List.copyOf(used);
    }

    private static BiomeGraph forbidUsedPair(BiomeGraph graph, WorldLayout world, SplittableRandom random) {
        List<AllowedPair> used = usedPairs(world).stream().filter(pair -> allowed(graph, pair)).toList();
        if (used.isEmpty()) {
            throw new IllegalArgumentException("the world uses no pair the graph still allows");
        }
        AllowedPair forbidden = pick(used, random);
        List<AllowedPair> pairs = graph.allowedPairs().stream()
            .filter(pair -> !(pair.first().equals(forbidden.first()) && pair.second().equals(forbidden.second()))).toList();
        return new BiomeGraph(graph.biomes(), pairs, graph.borderNeighbours(), graph.spawnBiomes());
    }

    private static boolean allowed(BiomeGraph graph, AllowedPair pair) {
        return graph.allowedNeighbours(pair.first()).contains(pair.second());
    }

    /** One hex width off the maximum, never below the minimum. */
    private static BiomeGraph narrowSize(BiomeGraph graph, SplittableRandom random) {
        List<BiomeNode> wide = graph.biomes().stream().filter(node -> node.width().maxBlocks() > node.width().minBlocks()).toList();
        if (wide.isEmpty()) {
            throw new IllegalArgumentException("every width range is already a single value");
        }
        BiomeNode node = pick(wide, random);
        WidthRange width = node.width();
        WidthRange narrowed = new WidthRange(width.minBlocks(), Math.max(width.minBlocks(), width.maxBlocks() - HexUnits.HEX_WIDTH_BLOCKS));
        return replaceNode(graph, new BiomeNode(node.id(), narrowed, node.maxWidthBlocks(), node.shape(), node.requirements()));
    }

    private static BiomeGraph tightenShape(BiomeGraph graph, SplittableRandom random) {
        List<BiomeNode> compact = graph.biomes().stream()
            .filter(node -> node.shape() instanceof CompactShape shape && tightened(shape) >= ShapeProfile.MINIMUM_RATIO).toList();
        if (compact.isEmpty()) {
            throw new IllegalArgumentException("no compact biome left to tighten");
        }
        BiomeNode node = pick(compact, random);
        CompactShape tighter = new CompactShape(tightened((CompactShape) node.shape()));
        return replaceNode(graph, new BiomeNode(node.id(), node.width(), node.maxWidthBlocks(), tighter, node.requirements()));
    }

    private static double tightened(CompactShape shape) {
        return Math.round((shape.maxPerimeterRatio() - RATIO_STEP) * RATIO_GRID) / RATIO_GRID;
    }

    /** A copy of an existing biome under a new id: same rules, same neighbours, same border membership. */
    private static BiomeGraph addBiome(BiomeGraph graph, SplittableRandom random) {
        if (graph.biomes().isEmpty()) {
            throw new IllegalArgumentException("a graph with no biome has none to copy");
        }
        BiomeNode model = pick(graph.biomes(), random);
        BiomeId id = new BiomeId(ADDED_NAMESPACE, model.id().path() + "_" + graph.biomes().size());
        if (graph.biomes().stream().anyMatch(node -> node.id().equals(id))) {
            throw new IllegalArgumentException("the graph already holds " + id);
        }
        List<BiomeNode> nodes = new ArrayList<>(graph.biomes());
        nodes.add(new BiomeNode(id, model.width(), model.maxWidthBlocks(), model.shape(), model.requirements()));
        List<AllowedPair> pairs = new ArrayList<>(graph.allowedPairs());
        for (AllowedPair pair : graph.allowedPairs()) {
            copyPair(pair, model.id(), id).ifPresent(pairs::add);
        }
        TreeSet<BiomeId> border = new TreeSet<>(graph.borderNeighbours());
        if (border.contains(model.id())) {
            border.add(id);
        }
        return new BiomeGraph(nodes, pairs, border, graph.spawnBiomes());
    }

    /** A biome the world uses leaves the graph with its pairs and border entry; requirements lose it as an alternative, and drop when none is left. */
    private static BiomeGraph removeUsedBiome(BiomeGraph graph, WorldLayout world, SplittableRandom random) {
        List<BiomeId> used = graph.biomes().stream().map(BiomeNode::id).filter(world.biomeByCell()::contains).toList();
        if (used.size() < 2) {
            throw new IllegalArgumentException("the world uses " + used.size() + " biome of the graph; removing it would leave nothing to repair from");
        }
        BiomeId removed = pick(used, random);
        List<BiomeNode> nodes = graph.biomes().stream().filter(node -> !node.id().equals(removed)).map(node -> withoutAlternative(node, removed)).toList();
        List<AllowedPair> pairs = graph.allowedPairs().stream().filter(pair -> !pair.first().equals(removed) && !pair.second().equals(removed)).toList();
        TreeSet<BiomeId> border = new TreeSet<>(graph.borderNeighbours());
        border.remove(removed);
        TreeSet<BiomeId> spawn = new TreeSet<>(graph.spawnBiomes());
        spawn.remove(removed);
        return new BiomeGraph(nodes, pairs, border, spawn);
    }

    private static BiomeNode withoutAlternative(BiomeNode node, BiomeId removed) {
        List<Requirement> requirements = node.requirements().stream()
            .map(requirement -> requirement.alternatives().stream().filter(alternative -> !alternative.equals(removed)).toList())
            .filter(alternatives -> !alternatives.isEmpty()).map(Requirement::new).toList();
        return new BiomeNode(node.id(), node.width(), node.maxWidthBlocks(), node.shape(), requirements);
    }

    /** The model's pair with the copy in its place, blend width kept. */
    private static Optional<AllowedPair> copyPair(AllowedPair pair, BiomeId model, BiomeId copy) {
        if (pair.first().equals(model)) {
            return Optional.of(new AllowedPair(copy, pair.second(), pair.blendWidthBlocks()));
        }
        if (pair.second().equals(model)) {
            return Optional.of(new AllowedPair(pair.first(), copy, pair.blendWidthBlocks()));
        }
        return Optional.empty();
    }

    private static BiomeGraph replaceNode(BiomeGraph graph, BiomeNode replacement) {
        if (graph.biomes().stream().noneMatch(node -> node.id().equals(replacement.id()))) {
            throw new IllegalArgumentException("the graph holds no " + replacement.id() + " to replace");
        }
        List<BiomeNode> nodes = graph.biomes().stream().map(node -> node.id().equals(replacement.id()) ? replacement : node).toList();
        return new BiomeGraph(nodes, graph.allowedPairs(), graph.borderNeighbours(), graph.spawnBiomes());
    }

    private static <T> T pick(List<T> items, SplittableRandom random) {
        return items.get(random.nextInt(items.size()));
    }
}
