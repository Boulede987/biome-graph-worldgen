package biomegraph.hex;

/** Hexes one region may cover; empty when no whole count fits the width range. */
public record HexCountRange(int min, int max) {

    public boolean isEmpty() {
        return min > max;
    }
}
