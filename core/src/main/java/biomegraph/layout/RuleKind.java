package biomegraph.layout;

/** Kinds of rule a layout can break. Depth is not listed: legal contacts and a legal rim already imply it. */
public enum RuleKind {
    PRESENCE,
    SIZE,
    ADJACENCY,
    BORDER,
    SHAPE,
    REQUIREMENT
}
