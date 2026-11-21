package biomegraph.graph;

/** A biome as {@code namespace:path}; no Minecraft type so core stays plain Java. */
public record BiomeId(String namespace, String path) implements Comparable<BiomeId> {

    private static final String SEPARATOR = ":";

    public BiomeId {
        if (namespace == null || namespace.isBlank() || namespace.contains(SEPARATOR)) {
            throw new IllegalArgumentException("BiomeId namespace must be non-blank without ':', got '" + namespace + "'");
        }
        if (path == null || path.isBlank() || path.contains(SEPARATOR)) {
            throw new IllegalArgumentException("BiomeId path must be non-blank without ':', got '" + path + "'");
        }
    }

    public static BiomeId parse(String text) {
        int separatorIndex = text.indexOf(SEPARATOR);
        if (separatorIndex < 0) {
            throw new IllegalArgumentException("BiomeId must be 'namespace:path', got '" + text + "'");
        }
        return new BiomeId(text.substring(0, separatorIndex), text.substring(separatorIndex + 1));
    }

    @Override
    public int compareTo(BiomeId other) {
        int namespaceOrder = namespace.compareTo(other.namespace);
        return namespaceOrder != 0 ? namespaceOrder : path.compareTo(other.path);
    }

    @Override
    public String toString() {
        return namespace + SEPARATOR + path;
    }
}
