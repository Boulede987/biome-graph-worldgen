package biomegraph.io;

import static biomegraph.io.GraphSchema.ALLOWED_NEIGHBOURS;
import static biomegraph.io.GraphSchema.ALLOWED_PAIRS;
import static biomegraph.io.GraphSchema.BIOMES;
import static biomegraph.io.GraphSchema.BIOME_KEYS;
import static biomegraph.io.GraphSchema.BLEND_WIDTH_BLOCKS;
import static biomegraph.io.GraphSchema.BORDER;
import static biomegraph.io.GraphSchema.BORDER_KEYS;
import static biomegraph.io.GraphSchema.COMPACT;
import static biomegraph.io.GraphSchema.COMPACT_KEYS;
import static biomegraph.io.GraphSchema.ELONGATED;
import static biomegraph.io.GraphSchema.ELONGATED_KEYS;
import static biomegraph.io.GraphSchema.GRAPH_SUBJECT;
import static biomegraph.io.GraphSchema.ID;
import static biomegraph.io.GraphSchema.MAX;
import static biomegraph.io.GraphSchema.MAX_PERIMETER_RATIO;
import static biomegraph.io.GraphSchema.MAX_WIDTH_BLOCKS;
import static biomegraph.io.GraphSchema.MIN;
import static biomegraph.io.GraphSchema.MIN_PERIMETER_RATIO;
import static biomegraph.io.GraphSchema.PAIR_BIOMES;
import static biomegraph.io.GraphSchema.PAIR_KEYS;
import static biomegraph.io.GraphSchema.PROFILE;
import static biomegraph.io.GraphSchema.REQUIREMENTS;
import static biomegraph.io.GraphSchema.ROOT_KEYS;
import static biomegraph.io.GraphSchema.SCHEMA_VERSION;
import static biomegraph.io.GraphSchema.SHAPE;
import static biomegraph.io.GraphSchema.RELIEFS;
import static biomegraph.io.GraphSchema.SPAWN;
import static biomegraph.io.GraphSchema.VERSION;
import static biomegraph.io.GraphSchema.WIDTH_BLOCKS;
import static biomegraph.io.GraphSchema.WIDTH_KEYS;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeMap;
import java.util.Map;
import java.util.TreeSet;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.ElongatedShape;
import biomegraph.graph.GraphRuleException;
import biomegraph.graph.ReliefId;
import biomegraph.graph.Requirement;
import biomegraph.graph.ShapeProfile;
import biomegraph.graph.WidthRange;

/** Reads the graph file (field names in {@link GraphSchema}); any defect is a {@link GraphRuleException}. */
public final class GraphReader {

    private static final int PAIR_SIZE = 2;

    private GraphReader() {
    }

    public static BiomeGraph read(Path file) throws IOException {
        return read(Files.readString(file, StandardCharsets.UTF_8));
    }

    public static BiomeGraph read(String json) {
        JsonFields graph = JsonFields.of(GRAPH_SUBJECT, "root", parse(json), ROOT_KEYS);
        checkVersion(graph);
        List<BiomeNode> biomes = graph.list(BIOMES).stream().map(GraphReader::readBiome).toList();
        TreeSet<BiomeId> spawnBiomes = spawnBiomes(graph.list(BIOMES), biomes);
        Map<BiomeId, List<ReliefId>> reliefs = reliefs(graph.list(BIOMES), biomes);
        List<AllowedPair> pairs = graph.list(ALLOWED_PAIRS).stream().map(GraphReader::readPair).toList();
        JsonFields border = graph.object(BORDER, BORDER_KEYS);
        TreeSet<BiomeId> borderNeighbours = new TreeSet<>(readIds(border, BORDER, border.list(ALLOWED_NEIGHBOURS)));
        return graph.build(BIOMES, () -> new BiomeGraph(biomes, pairs, borderNeighbours, spawnBiomes, reliefs));
    }

    private static Object parse(String json) {
        try {
            return MinimalJson.parse(json);
        } catch (IllegalArgumentException | IndexOutOfBoundsException malformed) {
            throw new GraphRuleException(GRAPH_SUBJECT, "json", "is not valid JSON: " + malformed.getMessage());
        }
    }

    private static void checkVersion(JsonFields graph) {
        int version = graph.integer(SCHEMA_VERSION);
        if (version != VERSION) {
            throw new GraphRuleException(GRAPH_SUBJECT, SCHEMA_VERSION, "is " + version + ", this reader supports " + VERSION);
        }
    }

    private static BiomeNode readBiome(Object value) {
        String idText = idOf(value);
        JsonFields biome = JsonFields.of(idText, BIOMES, value, BIOME_KEYS);
        BiomeId id = biome.build(ID, () -> BiomeId.parse(idText));
        JsonFields width = biome.object(WIDTH_BLOCKS, WIDTH_KEYS);
        WidthRange range = biome.build(WIDTH_BLOCKS, () -> new WidthRange(width.integer(MIN), width.integer(MAX)));
        ShapeProfile shape = readShape(biome);
        List<Requirement> requirements = biome.optionalList(REQUIREMENTS)
            .map(list -> list.stream().map(alternatives -> readRequirement(biome, alternatives)).toList())
            .orElse(List.of());
        return biome.build(MAX_WIDTH_BLOCKS, () -> new BiomeNode(id, range, biome.optionalInteger(MAX_WIDTH_BLOCKS), shape, requirements));
    }

    /** Called once every biome was read, so ids and keys are already checked. */
    /** The biomes flagged as spawn; {@code biomes} holds each JSON biome already read, at the same index. */
    private static TreeSet<BiomeId> spawnBiomes(List<?> biomeJson, List<BiomeNode> biomes) {
        TreeSet<BiomeId> spawn = new TreeSet<>();
        for (int index = 0; index < biomes.size(); index++) {
            addIfSpawn(spawn, biomeJson.get(index), biomes.get(index).id());
        }
        return spawn;
    }

    private static void addIfSpawn(TreeSet<BiomeId> spawn, Object biomeJson, BiomeId id) {
        if (isSpawn(biomeJson)) {
            spawn.add(id);
        }
    }

    private static boolean isSpawn(Object biome) {
        return JsonFields.of(idOf(biome), BIOMES, biome, BIOME_KEYS).optionalBoolean(SPAWN, false);
    }

    /** Each biome's listed reliefs; {@code biomes} holds each JSON biome already read, at the same index. */
    private static Map<BiomeId, List<ReliefId>> reliefs(List<?> biomeJson, List<BiomeNode> biomes) {
        Map<BiomeId, List<ReliefId>> reliefs = new TreeMap<>();
        for (int index = 0; index < biomes.size(); index++) {
            addReliefs(reliefs, biomeJson.get(index), biomes.get(index).id());
        }
        return reliefs;
    }

    private static void addReliefs(Map<BiomeId, List<ReliefId>> reliefs, Object biomeJson, BiomeId id) {
        JsonFields biome = JsonFields.of(idOf(biomeJson), BIOMES, biomeJson, BIOME_KEYS);
        biome.optionalList(RELIEFS).ifPresent(list -> reliefs.put(id, list.stream().map(value -> readRelief(biome, value)).toList()));
    }

    private static ReliefId readRelief(JsonFields owner, Object value) {
        if (!(value instanceof String text)) {
            throw new GraphRuleException(owner.subject(), RELIEFS, "relief ids must be strings, got " + value);
        }
        return owner.build(RELIEFS, () -> ReliefId.parse(text));
    }

    private static String idOf(Object biome) {
        if (!(biome instanceof Map<?, ?> fields) || !(fields.get(ID) instanceof String id)) {
            throw new GraphRuleException("a biome", ID, "every biome must be an object with a string '" + ID + "'");
        }
        return id;
    }

    private static ShapeProfile readShape(JsonFields biome) {
        String profile = profileOf(biome);
        return switch (profile) {
            case COMPACT -> {
                JsonFields compact = biome.object(SHAPE, COMPACT_KEYS);
                yield biome.build(SHAPE, () -> new CompactShape(compact.number(MAX_PERIMETER_RATIO)));
            }
            case ELONGATED -> {
                JsonFields elongated = biome.object(SHAPE, ELONGATED_KEYS);
                yield biome.build(SHAPE, () -> new ElongatedShape(elongated.number(MIN_PERIMETER_RATIO)));
            }
            default -> throw new GraphRuleException(biome.subject(), SHAPE, "profile '" + profile + "' is not compact or elongated");
        };
    }

    private static String profileOf(JsonFields biome) {
        if (!(biome.value(SHAPE) instanceof Map<?, ?> shape) || !(shape.get(PROFILE) instanceof String profile)) {
            throw new GraphRuleException(biome.subject(), SHAPE, "must be an object with a string '" + PROFILE + "'");
        }
        return profile;
    }

    private static Requirement readRequirement(JsonFields biome, Object alternatives) {
        if (!(alternatives instanceof List<?> list)) {
            throw new GraphRuleException(biome.subject(), REQUIREMENTS, "each requirement must be an array of alternatives");
        }
        List<BiomeId> ids = readIds(biome, REQUIREMENTS, list);
        return biome.build(REQUIREMENTS, () -> new Requirement(ids));
    }

    private static AllowedPair readPair(Object value) {
        JsonFields pair = JsonFields.of(GRAPH_SUBJECT, ALLOWED_PAIRS, value, PAIR_KEYS);
        List<BiomeId> ids = readIds(pair, ALLOWED_PAIRS, pair.list(PAIR_BIOMES));
        if (ids.size() != PAIR_SIZE) {
            throw new GraphRuleException(GRAPH_SUBJECT, ALLOWED_PAIRS, "a pair needs exactly two biomes, got " + ids);
        }
        return new AllowedPair(ids.get(0), ids.get(1), pair.optionalInteger(BLEND_WIDTH_BLOCKS));
    }

    private static List<BiomeId> readIds(JsonFields owner, String field, List<?> values) {
        return values.stream().map(value -> readId(owner, field, value)).toList();
    }

    private static BiomeId readId(JsonFields owner, String field, Object value) {
        if (!(value instanceof String text)) {
            throw new GraphRuleException(owner.subject(), field, "biome ids must be strings, got " + value);
        }
        return owner.build(field, () -> BiomeId.parse(text));
    }
}
