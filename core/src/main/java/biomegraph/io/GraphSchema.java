package biomegraph.io;

import java.util.Set;

/** Field names of the graph file, shared by reader and writer. */
final class GraphSchema {

    static final int VERSION = 1;
    static final String GRAPH_SUBJECT = "graph";

    static final String SCHEMA_VERSION = "schemaVersion";
    static final String BIOMES = "biomes";
    static final String ALLOWED_PAIRS = "allowedPairs";
    static final String BORDER = "border";
    static final Set<String> ROOT_KEYS = Set.of(SCHEMA_VERSION, BIOMES, ALLOWED_PAIRS, BORDER);

    static final String ID = "id";
    static final String WIDTH_BLOCKS = "widthBlocks";
    static final String MAX_WIDTH_BLOCKS = "maxWidthBlocks";
    static final String SHAPE = "shape";
    static final String REQUIREMENTS = "requirements";
    static final String SPAWN = "spawn";
    static final String RELIEFS = "reliefs";
    static final Set<String> BIOME_KEYS = Set.of(ID, WIDTH_BLOCKS, MAX_WIDTH_BLOCKS, SHAPE, REQUIREMENTS, SPAWN, RELIEFS);

    static final String MIN = "min";
    static final String MAX = "max";
    static final Set<String> WIDTH_KEYS = Set.of(MIN, MAX);

    static final String PROFILE = "profile";
    static final String COMPACT = "compact";
    static final String ELONGATED = "elongated";
    static final String MAX_PERIMETER_RATIO = "maxPerimeterRatio";
    static final String MIN_PERIMETER_RATIO = "minPerimeterRatio";
    static final Set<String> COMPACT_KEYS = Set.of(PROFILE, MAX_PERIMETER_RATIO);
    static final Set<String> ELONGATED_KEYS = Set.of(PROFILE, MIN_PERIMETER_RATIO);

    static final String PAIR_BIOMES = "biomes";
    static final String BLEND_WIDTH_BLOCKS = "blendWidthBlocks";
    static final Set<String> PAIR_KEYS = Set.of(PAIR_BIOMES, BLEND_WIDTH_BLOCKS);

    static final String ALLOWED_NEIGHBOURS = "allowedNeighbours";
    static final Set<String> BORDER_KEYS = Set.of(ALLOWED_NEIGHBOURS);

    private GraphSchema() {
    }
}
