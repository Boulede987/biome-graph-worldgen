package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class GraphFingerprintTest {

    private static final String GRAPH = "{\"schemaVersion\": 1}";
    private static final List<String> WORLDS = List.of("radius 0\ntest:sea\n", "radius 0\ntest:land\n");
    private static final String PINNED = "8aa211afe7900b1d68e6cbec4e9166b3085d607ebaed42abf5b9cbc1f7e27ae2";

    @Test
    void theSameFilesGiveTheSameFingerprint() {
        assertEquals(GraphFingerprint.of(GRAPH, WORLDS), GraphFingerprint.of(GRAPH, List.copyOf(WORLDS)));
    }

    @Test
    void anEditedGraphChangesTheFingerprint() {
        assertNotEquals(GraphFingerprint.of(GRAPH, WORLDS), GraphFingerprint.of(GRAPH + " ", WORLDS));
    }

    @Test
    void anEditedOrReorderedWorldChangesTheFingerprint() {
        String fingerprint = GraphFingerprint.of(GRAPH, WORLDS);

        assertNotEquals(fingerprint, GraphFingerprint.of(GRAPH, List.of(WORLDS.get(0))));
        assertNotEquals(fingerprint, GraphFingerprint.of(GRAPH, List.of(WORLDS.get(1), WORLDS.get(0))));
    }

    @Test
    void lineEndingsDoNotChangeTheFingerprint() {
        List<String> windowsWorlds = WORLDS.stream().map(world -> world.replace("\n", "\r\n")).toList();

        assertEquals(GraphFingerprint.of(GRAPH, WORLDS), GraphFingerprint.of(GRAPH, windowsWorlds));
    }

    /** Pinned: a change of hashing makes every existing world refuse to load, so it must be deliberate. */
    @Test
    void theFingerprintOfFixedFilesIsPinned() {
        assertEquals(PINNED, GraphFingerprint.of(GRAPH, WORLDS));
    }

    /** Lengths are hashed with the texts, so moving text from one file to the next is seen. */
    @Test
    void movingTextBetweenFilesChangesTheFingerprint() {
        assertNotEquals(GraphFingerprint.of("ab", List.of("c")), GraphFingerprint.of("a", List.of("bc")));
    }
}
