package biomegraph.builder;

/** What could fill a hole a failed build leaves. */
public enum HoleVerdict {
    /** No biome is legal beside every biome around it. */
    NO_FILLER,
    /** Legal biomes exist, but none has a neighbouring region with room or a minimum the hole holds. */
    TOO_SMALL,
    /** A neighbouring region could grow into it, or a new region of a legal biome fits. */
    FILLABLE
}
