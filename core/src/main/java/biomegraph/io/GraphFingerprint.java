package biomegraph.io;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * SHA-256 of a graph file and its library world files, in the order the generator receives them. A
 * world stores it at creation; a different one at load means its chunks no longer match the map.
 * Line endings are made uniform first: a git checkout or an editor may change them, not the map.
 */
public final class GraphFingerprint {

    private static final String ALGORITHM = "SHA-256";
    private static final String WINDOWS_LINE_END = "\r\n";
    private static final String OLD_MAC_LINE_END = "\r";
    private static final String LINE_END = "\n";

    private GraphFingerprint() {
    }

    public static String of(String graphText, List<String> worldTexts) {
        MessageDigest digest = sha256();
        add(digest, graphText);
        worldTexts.forEach(world -> add(digest, world));
        return HexFormat.of().formatHex(digest.digest());
    }

    /** Each text is preceded by its byte length, so no two lists of texts hash the same bytes. */
    private static void add(MessageDigest digest, String text) {
        byte[] bytes = text.replace(WINDOWS_LINE_END, LINE_END).replace(OLD_MAC_LINE_END, LINE_END).getBytes(StandardCharsets.UTF_8);
        digest.update((bytes.length + ":").getBytes(StandardCharsets.UTF_8));
        digest.update(bytes);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance(ALGORITHM);
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(ALGORITHM + " is required by every Java runtime", missing);
        }
    }
}
