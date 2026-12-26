package biomegraph.graph;

/** A relief as {@code namespace:path}: the id of a vanilla density function of the relief type, from a datapack. */
public record ReliefId(String namespace, String path) implements Comparable<ReliefId> {

    private static final String SEPARATOR = ":";

    public ReliefId {
        if (namespace == null || namespace.isBlank() || namespace.contains(SEPARATOR)) {
            throw new IllegalArgumentException("ReliefId namespace must be non-blank without ':', got '" + namespace + "'");
        }
        if (path == null || path.isBlank() || path.contains(SEPARATOR)) {
            throw new IllegalArgumentException("ReliefId path must be non-blank without ':', got '" + path + "'");
        }
    }

    public static ReliefId parse(String text) {
        int separatorIndex = text.indexOf(SEPARATOR);
        if (separatorIndex < 0) {
            throw new IllegalArgumentException("ReliefId must be 'namespace:path', got '" + text + "'");
        }
        return new ReliefId(text.substring(0, separatorIndex), text.substring(separatorIndex + 1));
    }

    @Override
    public int compareTo(ReliefId other) {
        int namespaceOrder = namespace.compareTo(other.namespace);
        return namespaceOrder != 0 ? namespaceOrder : path.compareTo(other.path);
    }

    @Override
    public String toString() {
        return namespace + SEPARATOR + path;
    }
}
