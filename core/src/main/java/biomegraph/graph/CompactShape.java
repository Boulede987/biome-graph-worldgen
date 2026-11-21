package biomegraph.graph;

/** Blob-like region: perimeter at most {@code maxPerimeterRatio} times the smallest possible. */
public record CompactShape(double maxPerimeterRatio) implements ShapeProfile {

    public CompactShape {
        if (!(maxPerimeterRatio >= MINIMUM_RATIO)) {
            throw new IllegalArgumentException("maxPerimeterRatio must be >= 1, got " + maxPerimeterRatio);
        }
    }
}
