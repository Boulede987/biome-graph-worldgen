package biomegraph.layout;

/** Kinds of rule a layout can break. Depth is not listed: legal contacts and a legal rim already imply it. */
public enum RuleKind {
    SIZE,
    CONNECTIVITY,
    ADJACENCY,
    BORDER,
    SHAPE,
    REQUIREMENT
}
