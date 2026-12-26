package biomegraph.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.hex.BlockColumn;
import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.WorldLayout;
import biomegraph.warp.CellRaster;
import biomegraph.warp.WorldMap;

class WorldMapFileTest {

    private static final BiomeId SEA = new BiomeId("test", "sea");
    private static final BiomeId LAND = new BiomeId("test", "land");
    private static final BiomeId HILLS = new BiomeId("other", "hills");
    /** Biomes out of name order, so a read that sorted them would change the layout. */
    private static final WorldLayout LAYOUT = new WorldLayout(1, List.of(SEA, LAND, HILLS, SEA, LAND, SEA, SEA));
    private static final int[] CELLS = {1, 0, 2, 3, 4, 5, 6, 6};
    private static final boolean[] INSIDE = {false, true, true, false, true, false, false, true};
    private static final ReliefId PLAINS = new ReliefId("test", "relief/plains");
    private static final ReliefId FLAT = new ReliefId("test", "relief/flat");
    private static final List<ReliefId> RELIEFS = List.of(FLAT, PLAINS, FLAT, FLAT, PLAINS, FLAT, FLAT);
    private static final WorldMap MAP = new WorldMap(LAYOUT, CellRaster.of(-3, 2, 4, 2, CELLS, INSIDE), RELIEFS, 4);
    private static final String SOURCE = "probe.worldmap";
    /** Header ints: magic number, format version, radius, biome count. */
    private static final int VERSION_OFFSET = Integer.BYTES;
    private static final int RADIUS_OFFSET = Integer.BYTES * 2;
    private static final int LAYOUT_HEADER_INTS = 4;
    /** Spawn hex, min quart x, min quart z, then the raster width. */
    private static final int INTS_BEFORE_WIDTH = 3;
    private static final int MAP_RADIUS = 40;
    /** SHA-256 of every hex centre at radius 40, in cell order: the order the file's hex indices assume. */
    private static final String PINNED_CELL_ORDER = "dc8eede4c29801c7fd2554b2bfdcd7d4b297606fcde5a66d6eaf4d82125c8df1";

    @Test
    void aWorldMapReadsBackUnchanged(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("biomegraph").resolve("minecraft").resolve("overworld.worldmap");

        WorldMapFile.write(file, MAP);
        WorldMap read = WorldMapFile.read(file);

        assertEquals(LayoutHash.of(MAP.layout()), LayoutHash.of(read.layout()));
        assertEquals(MAP.raster().fingerprint(), read.raster().fingerprint());
        assertEquals(MAP.spawnCell(), read.spawnCell());
        assertEquals(RELIEFS, read.reliefByCell());
    }

    @Test
    void writingLeavesOnlyTheWorldMapFile(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("overworld.worldmap");

        WorldMapFile.write(file, MAP);

        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(file), files.toList());
        }
    }

    @Test
    void aCutFileIsReportedDamagedWithItsName() throws IOException {
        byte[] whole = bytesOf(MAP);
        byte[] cut = Arrays.copyOf(whole, whole.length / 2);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(cut));

        assertTrue(error.getMessage().startsWith(SOURCE + " is damaged: the file ends before"), error.getMessage());
    }

    @Test
    void anUnknownFormatVersionIsNamed() throws IOException {
        byte[] content = inflated(bytesOf(MAP));
        ByteBuffer.wrap(content).putInt(VERSION_OFFSET, WorldMapFile.FORMAT_VERSION + 1);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

        assertTrue(error.getMessage().contains("format version " + (WorldMapFile.FORMAT_VERSION + 1)), error.getMessage());
    }

    @Test
    void aCompressedFileWithAnotherMagicNumberIsNotAWorldMap() throws IOException {
        byte[] content = inflated(bytesOf(MAP));
        ByteBuffer.wrap(content).putInt(0, WorldMapFile.MAGIC + 1);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

        assertTrue(error.getMessage().startsWith(SOURCE + " is damaged: not a world map file"), error.getMessage());
    }

    @Test
    void aRadiusOutsideTheLimitsIsReportedDamaged() throws IOException {
        for (int radius : new int[] {-1, WorldMapFile.MAX_RADIUS + 1}) {
            byte[] content = inflated(bytesOf(MAP));
            ByteBuffer.wrap(content).putInt(RADIUS_OFFSET, radius);

            IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

            assertTrue(error.getMessage().contains("radius " + radius + " is outside"), error.getMessage());
        }
    }

    @Test
    void aRasterSizeOutsideTheLimitsIsReportedDamaged() throws IOException {
        for (int width : new int[] {0, -4, Integer.MAX_VALUE}) {
            byte[] content = inflated(bytesOf(MAP));
            ByteBuffer.wrap(content).putInt(widthOffset(), width);

            IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

            assertTrue(error.getMessage().contains("raster of " + width + " x"), error.getMessage());
        }
    }

    @Test
    void aSpawnHexOutsideTheLayoutIsReportedDamaged() throws IOException {
        byte[] content = inflated(bytesOf(MAP));
        ByteBuffer.wrap(content).putInt(widthOffset() - Integer.BYTES * INTS_BEFORE_WIDTH, LAYOUT.biomeByCell().size());

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

        assertTrue(error.getMessage().contains("spawn hex 7"), error.getMessage());
    }

    @Test
    void aFailedWriteLeavesNoFile(@TempDir Path folder) throws IOException {
        int radius = WorldMapFile.MAX_RADIUS + 1;
        WorldLayout tooLarge = new WorldLayout(radius, Collections.nCopies(HexLattice.cellCount(radius), SEA));
        WorldMap map = new WorldMap(tooLarge, CellRaster.of(0, 0, 1, 1, new int[] {0}, new boolean[] {true}),
            Collections.nCopies(HexLattice.cellCount(radius), FLAT), 0);

        assertThrows(IllegalArgumentException.class, () -> WorldMapFile.write(folder.resolve("overworld.worldmap"), map));

        try (Stream<Path> files = Files.list(folder)) {
            assertEquals(List.of(), files.toList());
        }
    }

    /** The file stores hex indices; a change of cell order would move every stored biome. Change it only with a new format version. */
    @Test
    void theCellOrderTheFormatAssumesIsPinned() throws Exception {
        HexBlockMapping mapping = HexBlockMapping.standard(MAP_RADIUS);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (int cell = 0; cell < HexLattice.cellCount(MAP_RADIUS); cell++) {
            digest.update(centreBytes(mapping.centreOf(cell)));
        }

        assertEquals(PINNED_CELL_ORDER, HexFormat.of().formatHex(digest.digest()),
            "the hex cell order changed: stored world maps would read wrong; bump WorldMapFile.FORMAT_VERSION and update this pin");
    }

    @Test
    void anotherFileInItsPlaceIsReportedDamaged() {
        byte[] text = "radius 1\n".getBytes(StandardCharsets.UTF_8);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(text));

        assertTrue(error.getMessage().startsWith(SOURCE + " is damaged: not compressed"), error.getMessage());
    }

    @Test
    void bytesAfterTheMapAreReportedDamaged() throws IOException {
        byte[] content = inflated(bytesOf(MAP));
        byte[] longer = Arrays.copyOf(content, content.length + 1);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(longer)));

        assertTrue(error.getMessage().contains("bytes follow the end"), error.getMessage());
    }

    @Test
    void aHexNamingNoListedBiomeIsReportedDamaged() throws IOException {
        byte[] content = inflated(bytesOf(MAP));
        int firstHexIndex = firstHexOffset();
        ByteBuffer.wrap(content).putInt(firstHexIndex, MAP.biomes().size());

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> readBytes(deflated(content)));

        assertTrue(error.getMessage().contains("hex 0 names biome 3 of 3"), error.getMessage());
    }

    /** The layout header, then each name as a two-byte length and its UTF-8 bytes. */
    private static int firstHexOffset() {
        return Integer.BYTES * LAYOUT_HEADER_INTS + MAP.biomes().stream().mapToInt(biome -> nameBytes(biome.toString())).sum();
    }

    private static int nameBytes(String name) {
        return Short.BYTES + name.getBytes(StandardCharsets.UTF_8).length;
    }

    /** After the hex biome indices: the relief table, each hex's relief index, spawn hex, min quart x, min quart z. */
    private static int widthOffset() {
        int reliefTable = Integer.BYTES + MAP.reliefs().stream().mapToInt(relief -> nameBytes(relief.toString())).sum();
        return firstHexOffset() + reliefTable + Integer.BYTES * (LAYOUT.biomeByCell().size() * 2 + INTS_BEFORE_WIDTH);
    }

    private static byte[] centreBytes(BlockColumn centre) {
        return ByteBuffer.allocate(Integer.BYTES * 2).putInt(centre.blockX()).putInt(centre.blockZ()).array();
    }

    private static byte[] bytesOf(WorldMap map) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        WorldMapFile.write(out, map);
        return out.toByteArray();
    }

    private static WorldMap readBytes(byte[] bytes) throws IOException {
        return WorldMapFile.read(new ByteArrayInputStream(bytes), SOURCE);
    }

    private static byte[] inflated(byte[] bytes) throws IOException {
        try (InputStream in = new InflaterInputStream(new ByteArrayInputStream(bytes))) {
            return in.readAllBytes();
        }
    }

    private static byte[] deflated(byte[] bytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(out)) {
            deflater.write(bytes);
        }
        return out.toByteArray();
    }
}
