package biomegraph.io;

import static biomegraph.io.GraphSchema.ALLOWED_NEIGHBOURS;
import static biomegraph.io.GraphSchema.ALLOWED_PAIRS;
import static biomegraph.io.GraphSchema.BIOMES;
import static biomegraph.io.GraphSchema.BLEND_WIDTH_BLOCKS;
import static biomegraph.io.GraphSchema.BORDER;
import static biomegraph.io.GraphSchema.COMPACT;
import static biomegraph.io.GraphSchema.ELONGATED;
import static biomegraph.io.GraphSchema.ID;
import static biomegraph.io.GraphSchema.MAX;
import static biomegraph.io.GraphSchema.MAX_PERIMETER_RATIO;
import static biomegraph.io.GraphSchema.MAX_WIDTH_BLOCKS;
import static biomegraph.io.GraphSchema.MIN;
import static biomegraph.io.GraphSchema.MIN_PERIMETER_RATIO;
import static biomegraph.io.GraphSchema.PAIR_BIOMES;
import static biomegraph.io.GraphSchema.PROFILE;
import static biomegraph.io.GraphSchema.REQUIREMENTS;
import static biomegraph.io.GraphSchema.SCHEMA_VERSION;
import static biomegraph.io.GraphSchema.SHAPE;
import static biomegraph.io.GraphSchema.RELIEFS;
import static biomegraph.io.GraphSchema.SPAWN;
import static biomegraph.io.GraphSchema.VERSION;
import static biomegraph.io.GraphSchema.WIDTH_BLOCKS;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.ReliefId;
import biomegraph.graph.Requirement;
import biomegraph.graph.ShapeProfile;

/** Writes the graph file; output is sorted and stable so edits diff cleanly. */
public final class GraphWriter {

    private GraphWriter() {
    }

    public static void write(BiomeGraph graph, Path file) throws IOException {
        Files.writeString(file, write(graph), StandardCharsets.UTF_8);
    }

    public static String write(BiomeGraph graph) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put(SCHEMA_VERSION, VERSION);
        root.put(BIOMES, graph.biomes().stream().map(node -> biome(node, graph.spawnBiomes().contains(node.id()), graph.reliefsOf(node.id()))).toList());
        root.put(ALLOWED_PAIRS, graph.allowedPairs().stream().map(GraphWriter::pair).toList());
        root.put(BORDER, Map.of(ALLOWED_NEIGHBOURS, names(graph.borderNeighbours())));
        return MinimalJson.write(root);
    }

    private static Map<String, Object> biome(BiomeNode node, boolean spawn, List<ReliefId> reliefs) {
        Map<String, Object> biome = new LinkedHashMap<>();
        biome.put(ID, node.id().toString());
        if (spawn) {
            biome.put(SPAWN, true);
        }
        Map<String, Object> width = new LinkedHashMap<>();
        width.put(MIN, node.width().minBlocks());
        width.put(MAX, node.width().maxBlocks());
        biome.put(WIDTH_BLOCKS, width);
        node.maxWidthBlocks().ifPresent(maxWidth -> biome.put(MAX_WIDTH_BLOCKS, maxWidth));
        biome.put(SHAPE, shape(node.shape()));
        if (!node.requirements().isEmpty()) {
            biome.put(REQUIREMENTS, node.requirements().stream().map(Requirement::alternatives).map(GraphWriter::names).toList());
        }
        if (!reliefs.isEmpty()) {
            biome.put(RELIEFS, reliefs.stream().map(ReliefId::toString).toList());
        }
        return biome;
    }

    private static Map<String, Object> shape(ShapeProfile profile) {
        Map<String, Object> shape = new LinkedHashMap<>();
        switch (profile) {
            case CompactShape compact -> {
                shape.put(PROFILE, COMPACT);
                shape.put(MAX_PERIMETER_RATIO, compact.maxPerimeterRatio());
            }
            case ElongatedShape elongated -> {
                shape.put(PROFILE, ELONGATED);
                shape.put(MIN_PERIMETER_RATIO, elongated.minPerimeterRatio());
            }
        }
        return shape;
    }

    private static Map<String, Object> pair(AllowedPair allowedPair) {
        Map<String, Object> pair = new LinkedHashMap<>();
        pair.put(PAIR_BIOMES, names(List.of(allowedPair.first(), allowedPair.second())));
        allowedPair.blendWidthBlocks().ifPresent(blend -> pair.put(BLEND_WIDTH_BLOCKS, blend));
        return pair;
    }

    private static List<String> names(Iterable<BiomeId> ids) {
        List<String> names = new ArrayList<>();
        ids.forEach(id -> names.add(id.toString()));
        return names;
    }
}
