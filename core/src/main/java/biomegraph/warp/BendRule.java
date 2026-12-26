package biomegraph.warp;

/** What a bend can break: each is a change the hex layout did not have. */
public enum BendRule {
    LOST,
    SPLIT,
    JOINED,
    FORBIDDEN_CONTACT,
    AREA,
    REQUIRED_CONTACT,
    /** Crossing jittered outlines left a sample next to a map hex in no hex. */
    GAP
}
