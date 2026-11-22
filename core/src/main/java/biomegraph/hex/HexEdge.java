package biomegraph.hex;

/** Two neighbouring cells of a {@link HexLattice}, {@code first < second}. */
public record HexEdge(int first, int second) {

    public HexEdge {
        if (first >= second) {
            throw new IllegalArgumentException("edge needs first < second, got " + first + ", " + second);
        }
    }
}
