package biomegraph.solver;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** SHA-256 of a layout, to compare worlds across separate runs. */
public final class LayoutHash {

    private static final String ALGORITHM = "SHA-256";

    private LayoutHash() {
    }

    public static String of(WorldLayout layout) {
        String text = layout.radius() + "|" + String.join(",", layout.biomeByCell().stream().map(Object::toString).toList());
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(ALGORITHM).digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(ALGORITHM + " is required by every Java runtime", missing);
        }
    }
}
