package biomegraph.io;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;

/**
 * A library world in UTF-8: a {@code radius <R>} line, then one biome id per hex in {@link HexLattice}
 * order, as {@link BiomeId#toString()} writes it and {@link BiomeId#parse} reads it. No blank line.
 */
public final class LayoutFile {

    /** One line end on every system, so a library world has the same bytes wherever it was written. */
    private static final String LINE_END = "\n";
    private static final String RADIUS_PREFIX = "radius ";
    private static final int HEADER_LINES = 1;

    private LayoutFile() {
    }

    public static void write(WorldLayout layout, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(RADIUS_PREFIX + layout.radius());
        layout.biomeByCell().forEach(biome -> lines.add(biome.toString()));
        Files.writeString(file, String.join(LINE_END, lines) + LINE_END, StandardCharsets.UTF_8);
    }

    public static WorldLayout read(Path file) throws IOException {
        return read(readLines(file), file.toString());
    }

    /** A world file's text; {@code source} names it in error messages. */
    public static WorldLayout read(String text, String source) {
        return read(text.lines().toList(), source);
    }

    private static WorldLayout read(List<String> lines, String source) {
        int radius = radius(source, lines);
        int expected = HexLattice.of(radius).cellCount();
        int listed = lines.size() - HEADER_LINES;
        if (listed != expected) {
            throw new IllegalArgumentException(source + ": radius " + radius + " needs " + expected + " hexes, the file lists " + listed);
        }
        List<BiomeId> biomes = new ArrayList<>(expected);
        for (int line = HEADER_LINES; line < lines.size(); line++) {
            biomes.add(biome(source, lines.get(line), line));
        }
        return new WorldLayout(radius, biomes);
    }

    private static List<String> readLines(Path file) throws IOException {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (CharacterCodingException notUtf8) {
            throw new IllegalArgumentException(file + ": not valid UTF-8", notUtf8);
        }
    }

    private static int radius(String source, List<String> lines) {
        if (lines.isEmpty() || !lines.get(0).startsWith(RADIUS_PREFIX)) {
            throw new IllegalArgumentException(source + ":1: first line must be '" + RADIUS_PREFIX + "<R>'");
        }
        String value = lines.get(0).substring(RADIUS_PREFIX.length()).trim();
        try {
            int radius = Integer.parseInt(value);
            if (radius < 0) {
                throw new IllegalArgumentException(source + ":1: radius must be >= 0, got " + radius);
            }
            return radius;
        } catch (NumberFormatException notNumber) {
            throw new IllegalArgumentException(source + ":1: radius must be a whole number, got '" + value + "'", notNumber);
        }
    }

    /** Line indexes count from 0; messages count from 1, as editors do. */
    private static BiomeId biome(String source, String text, int line) {
        if (text.isBlank()) {
            throw new IllegalArgumentException(source + ":" + (line + 1) + ": blank line, expected a biome id");
        }
        try {
            return BiomeId.parse(text.strip());
        } catch (IllegalArgumentException malformed) {
            throw new IllegalArgumentException(source + ":" + (line + 1) + ": " + malformed.getMessage(), malformed);
        }
    }
}
