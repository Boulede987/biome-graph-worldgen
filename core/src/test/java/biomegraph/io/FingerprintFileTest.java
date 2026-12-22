package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FingerprintFileTest {

    private static final String CREATED_WITH = "a".repeat(64);
    private static final String CHANGED = "b".repeat(64);

    @Test
    void aNewWorldStoresItsFingerprint(@TempDir Path world) throws IOException {
        FingerprintFile.checkOrWrite(world, CREATED_WITH);

        assertEquals(CREATED_WITH, Files.readString(world.resolve(FingerprintFile.NAME)).strip());
    }

    @Test
    void aWorldLoadsWhenItsFingerprintMatches(@TempDir Path world) throws IOException {
        FingerprintFile.checkOrWrite(world, CREATED_WITH);

        assertDoesNotThrow(() -> FingerprintFile.checkOrWrite(world, CREATED_WITH));
    }

    @Test
    void aChangedFingerprintStopsLoadingNamingTheWorldFolder(@TempDir Path world) throws IOException {
        FingerprintFile.checkOrWrite(world, CREATED_WITH);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> FingerprintFile.checkOrWrite(world, CHANGED));

        assertTrue(error.getMessage().contains(world.toString()), error.getMessage());
        assertEquals(CREATED_WITH, Files.readString(world.resolve(FingerprintFile.NAME)).strip());
    }

    @Test
    void anEmptyFingerprintFileStopsLoading(@TempDir Path world) throws IOException {
        Files.writeString(world.resolve(FingerprintFile.NAME), "");

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> FingerprintFile.checkOrWrite(world, CREATED_WITH));

        assertTrue(error.getMessage().contains("holds no fingerprint"), error.getMessage());
    }

    @Test
    void aGarbledFingerprintFileStopsLoading(@TempDir Path world) throws IOException {
        Files.writeString(world.resolve(FingerprintFile.NAME), "not a fingerprint");

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> FingerprintFile.checkOrWrite(world, CREATED_WITH));

        assertTrue(error.getMessage().contains("not a fingerprint"), error.getMessage());
    }

    @Test
    void writingLeavesOnlyTheFingerprintFile(@TempDir Path world) throws IOException {
        FingerprintFile.checkOrWrite(world, CREATED_WITH);

        try (Stream<Path> files = Files.list(world)) {
            assertEquals(List.of(world.resolve(FingerprintFile.NAME)), files.toList());
        }
    }
}
