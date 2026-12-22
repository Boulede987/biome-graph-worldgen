package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.hex.HexLattice;
import biomegraph.layout.RandomLayouts;
import biomegraph.layout.WorldLayout;

class LayoutFileTest {

    private static final int RADIUS = 6;
    private static final int BIOMES = 5;
    private static final long ANY_SEED = 3;
    private static final int SMALL_RADIUS = 1;
    private static final String HEADER = "radius " + SMALL_RADIUS + "\n";
    private static final String BIOME_LINE = "minecraft:ocean\n";
    private static final int SMALL_HEXES = HexLattice.of(SMALL_RADIUS).cellCount();

    @Test
    void aWrittenWorldReadsBackEqual(@TempDir Path folder) throws IOException {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, ANY_SEED);
        Path file = folder.resolve("world.txt");

        LayoutFile.write(world, file);
        WorldLayout read = LayoutFile.read(file);

        assertEquals(world.radius(), read.radius());
        assertEquals(world.biomeByCell(), read.biomeByCell());
    }

    @Test
    void aWorldReadFromTextEqualsTheWorldReadFromItsFile(@TempDir Path folder) throws IOException {
        WorldLayout world = RandomLayouts.grow(RADIUS, BIOMES, ANY_SEED);
        Path file = folder.resolve("world.txt");
        LayoutFile.write(world, file);

        WorldLayout read = LayoutFile.read(Files.readString(file), "pack:world.txt");

        assertEquals(world, read);
    }

    @Test
    void aBadBiomeLineInTextNamesItsSourceAndLine() {
        String text = HEADER + "not a biome id\n" + BIOME_LINE.repeat(SMALL_HEXES - 1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(text, "pack:world.txt"));

        assertTrue(error.getMessage().startsWith("pack:world.txt:2:"), error.getMessage());
    }

    @Test
    void aFileWithTooFewHexesIsRejected(@TempDir Path folder) throws IOException {
        Path file = write(folder, HEADER + BIOME_LINE.repeat(SMALL_HEXES - 1));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains("needs " + SMALL_HEXES + " hexes, the file lists " + (SMALL_HEXES - 1)), error.getMessage());
    }

    @Test
    void aFileWithTooManyHexesIsRejected(@TempDir Path folder) throws IOException {
        Path file = write(folder, HEADER + BIOME_LINE.repeat(SMALL_HEXES + 1));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains("the file lists " + (SMALL_HEXES + 1)), error.getMessage());
    }

    @Test
    void aFileWithoutTheRadiusLineIsRejected(@TempDir Path folder) throws IOException {
        Path file = write(folder, BIOME_LINE);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains(":1: first line must be 'radius <R>'"), error.getMessage());
    }

    @Test
    void anEmptyFileIsRejected(@TempDir Path folder) throws IOException {
        Path file = write(folder, "");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains(":1:"), error.getMessage());
    }

    @Test
    void aRadiusThatIsNotANumberIsRejectedWithItsLine(@TempDir Path folder) throws IOException {
        Path file = write(folder, "radius abc\n");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains(":1: radius must be a whole number, got 'abc'"), error.getMessage());
    }

    @Test
    void aBlankLineIsRejectedWithItsLineNumber(@TempDir Path folder) throws IOException {
        Path file = write(folder, HEADER + BIOME_LINE + "\n" + BIOME_LINE.repeat(SMALL_HEXES - 2));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains(":3: blank line"), error.getMessage());
    }

    @Test
    void aMalformedBiomeIdIsRejectedWithItsLineNumber(@TempDir Path folder) throws IOException {
        Path file = write(folder, HEADER + "ocean\n" + BIOME_LINE.repeat(SMALL_HEXES - 1));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> LayoutFile.read(file));

        assertTrue(error.getMessage().contains(":2: "), error.getMessage());
    }

    private static Path write(Path folder, String text) throws IOException {
        Path file = folder.resolve("world.txt");
        Files.writeString(file, text);
        return file;
    }
}
