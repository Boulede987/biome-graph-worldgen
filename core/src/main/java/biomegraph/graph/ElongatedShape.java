package biomegraph.graph;

/** Strip-like region (beaches): perimeter at least {@code minPerimeterRatio} times the smallest possible. */
public record ElongatedShape(double minPerimeterRatio) implements ShapeProfile {

    public ElongatedShape {
        if (!(minPerimeterRatio >= MINIMUM_RATIO)) {
            throw new IllegalArgumentException("minPerimeterRatio must be >= 1, got " + minPerimeterRatio);
        }
    }
}
