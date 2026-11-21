package biomegraph.graph;

/** Region width in blocks, per region of a biome. */
public record WidthRange(int minBlocks, int maxBlocks) {

    public WidthRange {
        if (minBlocks <= 0 || maxBlocks < minBlocks) {
            throw new IllegalArgumentException("width range needs 0 < min <= max, got " + minBlocks + ".." + maxBlocks);
        }
    }
}
