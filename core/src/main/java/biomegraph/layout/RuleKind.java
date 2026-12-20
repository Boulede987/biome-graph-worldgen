package biomegraph.layout;

/** Kinds of rule a layout can break. Depth is not listed: legal contacts and a legal rim already imply it. */
public enum RuleKind {
    PRESENCE,
    SIZE,
    ADJACENCY,
    BORDER,
    SHAPE,
    REQUIREMENT,
    /** The layout uses a biome the graph no longer has; the other rules need every biome, so they are not checked. */
    DELETED_BIOME
}
