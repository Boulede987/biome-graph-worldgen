package biomegraph.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/**
 * The {@link GraphFingerprint} a world was created with, kept in its folder. The map is regenerated at
 * every load, so a changed graph or library world would silently give chunks that no longer match.
 */
public final class FingerprintFile {

    public static final String NAME = "biomegraph-fingerprint.txt";
    private static final String PARTIAL_SUFFIX = ".partial";
    /** A SHA-256 in hex. */
    private static final Pattern FINGERPRINT_FORM = Pattern.compile("[0-9a-f]{64}");

    private FingerprintFile() {
    }

    /** Writes the fingerprint on a world's first load; on later loads, stops when it differs. */
    public static void checkOrWrite(Path worldFolder, String fingerprint) throws IOException {
        Path file = worldFolder.resolve(NAME);
        if (!Files.exists(file)) {
            write(file, fingerprint);
            return;
        }
        String createdWith = Files.readString(file, StandardCharsets.UTF_8).strip();
        if (!FINGERPRINT_FORM.matcher(createdWith).matches()) {
            throw new IllegalStateException(file.toAbsolutePath().normalize() + " holds no fingerprint (\"" + createdWith
                + "\"); restore it, or create a new world");
        }
        if (!createdWith.equals(fingerprint)) {
            throw new IllegalStateException("the biome graph or its library worlds changed since the world in " + worldFolder.toAbsolutePath().normalize()
                + " was created (fingerprint " + createdWith + ", now " + fingerprint + "); restore them or create a new world");
        }
    }

    /** Written aside then moved in one step: a crash mid-write must not leave a part file that blocks the world. */
    private static void write(Path file, String fingerprint) throws IOException {
        Path partial = file.resolveSibling(NAME + PARTIAL_SUFFIX);
        Files.writeString(partial, fingerprint + "\n", StandardCharsets.UTF_8);
        Files.move(partial, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
