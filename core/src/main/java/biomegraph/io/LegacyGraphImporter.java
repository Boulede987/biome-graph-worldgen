package biomegraph.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.GraphRuleException;
import biomegraph.graph.ShapeProfile;
import biomegraph.graph.WidthRange;

/**
 * Converts mineutze-worldgen's biome-graph.json. Widths are kept, selfAdjacencyLimit is dropped,
 * every ocean type may touch the border, beach is elongated (as the old fine stage forced).
 */
public final class LegacyGraphImporter {

    private static final String GRAPH_SUBJECT = "graph";
    private static final Set<String> ROOT_KEYS = Set.of("nodes", "edges", "groups");
    private static final Set<String> NODE_KEYS = Set.of("namespace", "path", "minWidthBlocks", "maxWidthBlocks", "selfAdjacencyLimit", "requirement");
    private static final Set<String> EDGE_KEYS = Set.of("aNamespace", "aPath", "bNamespace", "bPath", "blendWidthBlocks");
    private static final String OCEAN_SUFFIX = "ocean";
    private static final BiomeId ELONGATED_BIOME = BiomeId.parse("minecraft:beach");
    private static final double DEFAULT_PERIMETER_RATIO = 1.5;

    private LegacyGraphImporter() {
    }

    public static BiomeGraph importFile(Path file) throws IOException {
        return importText(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static BiomeGraph importText(String json) {
        JsonFields root = JsonFields.of(GRAPH_SUBJECT, "root", MinimalJson.parse(json), ROOT_KEYS);
        if (!root.list("groups").isEmpty()) {
            throw new GraphRuleException(GRAPH_SUBJECT, "groups", "are not supported by the importer; expand them into biomes first");
        }
        List<BiomeNode> biomes = root.list("nodes").stream().map(LegacyGraphImporter::node).toList();
        List<AllowedPair> pairs = root.list("edges").stream().map(LegacyGraphImporter::edge).toList();
        return new BiomeGraph(biomes, pairs, oceans(biomes));
    }

    private static BiomeNode node(Object value) {
        JsonFields node = JsonFields.of("a legacy node", "nodes", value, NODE_KEYS);
        BiomeId id = new BiomeId(node.string("namespace"), node.string("path"));
        JsonFields named = JsonFields.of(id.toString(), "nodes", value, NODE_KEYS);
        WidthRange width = named.build("minWidthBlocks", () -> new WidthRange(named.integer("minWidthBlocks"), named.integer("maxWidthBlocks")));
        return new BiomeNode(id, width, OptionalInt.empty(), shapeOf(id), LegacyRequirementText.parse(id.toString(), named.string("requirement")));
    }

    private static ShapeProfile shapeOf(BiomeId id) {
        return id.equals(ELONGATED_BIOME) ? new ElongatedShape(DEFAULT_PERIMETER_RATIO) : new CompactShape(DEFAULT_PERIMETER_RATIO);
    }

    private static AllowedPair edge(Object value) {
        JsonFields edge = JsonFields.of(GRAPH_SUBJECT, "edges", value, EDGE_KEYS);
        BiomeId first = new BiomeId(edge.string("aNamespace"), edge.string("aPath"));
        BiomeId second = new BiomeId(edge.string("bNamespace"), edge.string("bPath"));
        return new AllowedPair(first, second, OptionalInt.of(edge.integer("blendWidthBlocks")));
    }

    private static TreeSet<BiomeId> oceans(List<BiomeNode> biomes) {
        TreeSet<BiomeId> oceans = new TreeSet<>();
        biomes.stream().map(BiomeNode::id).filter(id -> id.path().endsWith(OCEAN_SUFFIX)).forEach(oceans::add);
        return oceans;
    }
}
