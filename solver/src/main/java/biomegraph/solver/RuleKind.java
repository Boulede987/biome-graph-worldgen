package biomegraph.solver;

/** Kinds of rule a conflict can name. STRUCTURE stands for the fixed parts: depth from the border, presence, one region per biome. */
public enum RuleKind {
    SIZE,
    SHAPE,
    REQUIREMENT,
    ADJACENCY,
    STRUCTURE
}
