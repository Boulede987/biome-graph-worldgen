package biomegraph.warp;

/**
 * How a relief meets its neighbours: {@code blendBlocks} each side of a border over which its finished
 * terrain mixes with theirs; {@code riseBlocks}, when above 0, the distance over which it rises out of
 * its lower neighbours, squashed toward their height at the border; {@code baseHeight}, the y a rising
 * neighbour starts from next to this relief, and the pivot of this relief's own height scale;
 * {@code heightScale}, the vertical stretch of this relief's density about its base height.
 */
public record ReliefBlending(int blendBlocks, int riseBlocks, int baseHeight, double heightScale) {

    public ReliefBlending {
        if (blendBlocks < 0) {
            throw new IllegalArgumentException("blend width must not be negative, got " + blendBlocks);
        }
        if (riseBlocks < 0) {
            throw new IllegalArgumentException("rise distance must not be negative, got " + riseBlocks);
        }
        if (!(heightScale > 0) || Double.isInfinite(heightScale)) {
            throw new IllegalArgumentException("height scale must be finite and above 0, got " + heightScale);
        }
    }

    public boolean rises() {
        return riseBlocks > 0;
    }

    /**
     * Whether this relief rises out of {@code neighbour}: out of any relief that does not rise, and out
     * of a rising one only when this one stands taller.
     */
    public boolean risesOutOf(ReliefBlending neighbour) {
        return rises() && (!neighbour.rises() || neighbour.heightScale < heightScale);
    }
}
