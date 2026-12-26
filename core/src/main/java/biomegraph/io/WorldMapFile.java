package biomegraph.io;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UTFDataFormatException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import java.util.zip.ZipException;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.warp.CellRaster;
import biomegraph.warp.WorldMap;

/**
 * A {@link WorldMap} as bytes, deflated: a magic number and format version, the biome names, each
 * hex's biome by its index in those names, the relief names and each hex's relief likewise, the spawn
 * hex, then the raster's bounds and every quart's cell and inside flag. Biomes and reliefs are stored
 * by name, so no graph edit can reorder them.
 */
public final class WorldMapFile {

    /** "BGWM": tells a world map from any other file put in its place. */
    static final int MAGIC = 0x4247574D;
    /** Also covers {@link HexLattice}'s cell order, which the file leaves implicit; a test pins it, and a change needs a new version. */
    public static final int FORMAT_VERSION = 2;
    /** Far past any map made (radius 40); a larger value is a damaged header, read before allocating. */
    static final int MAX_RADIUS = 100;
    /** About 8 times the radius-40 raster; caps what a damaged header can make the reader allocate. */
    static final int MAX_RASTER_SAMPLES = 1 << 25;
    private static final String PARTIAL_SUFFIX = ".partial";

    private WorldMapFile() {
    }

    /**
     * Written aside, forced to disk, then moved in one step: neither a crash nor a power cut may leave a
     * cut file in the player world, which would then refuse to load.
     */
    public static void write(Path file, WorldMap map) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path partial = file.resolveSibling(file.getFileName() + PARTIAL_SUFFIX);
        try {
            writeForced(partial, map);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | RuntimeException failed) {
            Files.deleteIfExists(partial);
            throw failed;
        }
    }

    public static WorldMap read(Path file) throws IOException {
        try (InputStream input = Files.newInputStream(file)) {
            return read(input, file.toAbsolutePath().normalize().toString());
        }
    }

    public static void write(OutputStream sink, WorldMap map) throws IOException {
        requireWithinLimits(map);
        DeflaterOutputStream deflated = new DeflaterOutputStream(sink);
        DataOutputStream output = new DataOutputStream(new BufferedOutputStream(deflated));
        output.writeInt(MAGIC);
        output.writeInt(FORMAT_VERSION);
        writeLayout(output, map.layout(), map.biomes());
        writeIndexed(output, map.reliefs().stream().map(ReliefId::toString).toList(), map.reliefByCell().stream().map(ReliefId::toString).toList());
        output.writeInt(map.spawnCell());
        writeRaster(output, map.raster());
        output.flush();
        deflated.finish();
    }

    /** {@code sourceName} names the file in error messages. */
    public static WorldMap read(InputStream source, String sourceName) throws IOException {
        DataInputStream input = new DataInputStream(new BufferedInputStream(new InflaterInputStream(source)));
        try {
            WorldMap map = readMap(input, sourceName);
            if (input.read() != -1) {
                throw damaged(sourceName, "bytes follow the end of the world map");
            }
            return map;
        } catch (EOFException cut) {
            throw damaged(sourceName, "the file ends before the world map does");
        } catch (ZipException notDeflated) {
            throw damaged(sourceName, "not compressed world map data (" + notDeflated.getMessage() + ")");
        } catch (UTFDataFormatException badName) {
            throw damaged(sourceName, "a biome name is not valid text (" + badName.getMessage() + ")");
        } catch (IllegalArgumentException inconsistent) {
            throw damaged(sourceName, inconsistent.getMessage());
        }
    }

    private static void writeForced(Path partial, WorldMap map) throws IOException {
        try (FileChannel channel = FileChannel.open(partial, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            write(Channels.newOutputStream(channel), map);
            channel.force(true);
        }
    }

    private static void requireWithinLimits(WorldMap map) {
        CellRaster raster = map.raster();
        if (map.layout().radius() > MAX_RADIUS || sampleCount(raster.widthQuarts(), raster.depthQuarts()) > MAX_RASTER_SAMPLES) {
            throw new IllegalArgumentException("a world map of radius " + map.layout().radius() + " and " + raster.widthQuarts() + " x "
                + raster.depthQuarts() + " quarts is past the file's limits (radius " + MAX_RADIUS + ", " + MAX_RASTER_SAMPLES + " quarts)");
        }
    }

    private static void writeLayout(DataOutputStream output, WorldLayout layout, List<BiomeId> biomes) throws IOException {
        output.writeInt(layout.radius());
        writeIndexed(output, biomes.stream().map(BiomeId::toString).toList(), layout.biomeByCell().stream().map(BiomeId::toString).toList());
    }

    /** The distinct names, then each hex's name by its index in them. */
    private static void writeIndexed(DataOutputStream output, List<String> names, List<String> nameByCell) throws IOException {
        output.writeInt(names.size());
        Map<String, Integer> indexOf = new HashMap<>();
        for (String name : names) {
            writeName(output, name, indexOf);
        }
        for (String name : nameByCell) {
            output.writeInt(indexOf.get(name));
        }
    }

    private static void writeName(DataOutputStream output, String name, Map<String, Integer> indexOf) throws IOException {
        indexOf.put(name, indexOf.size());
        output.writeUTF(name);
    }

    private static void writeRaster(DataOutputStream output, CellRaster raster) throws IOException {
        output.writeInt(raster.minQuartX());
        output.writeInt(raster.minQuartZ());
        output.writeInt(raster.widthQuarts());
        output.writeInt(raster.depthQuarts());
        for (int row = 0; row < raster.depthQuarts(); row++) {
            writeRasterRow(output, raster, row);
        }
    }

    private static void writeRasterRow(DataOutputStream output, CellRaster raster, int row) throws IOException {
        for (int column = 0; column < raster.widthQuarts(); column++) {
            writeSample(output, raster, column, row);
        }
    }

    private static void writeSample(DataOutputStream output, CellRaster raster, int column, int row) throws IOException {
        output.writeInt(raster.cellOfQuart(column, row));
        output.writeBoolean(raster.isInsideMapAtQuart(column, row));
    }

    private static WorldMap readMap(DataInputStream input, String sourceName) throws IOException {
        int magic = input.readInt();
        if (magic != MAGIC) {
            throw damaged(sourceName, "not a world map file (starts with " + Integer.toHexString(magic) + ")");
        }
        int version = input.readInt();
        if (version != FORMAT_VERSION) {
            throw new IllegalStateException(sourceName + ": world map format version " + version + ", this mod reads only version " + FORMAT_VERSION
                + "; open the player world with the mod version that created it");
        }
        WorldLayout layout = readLayout(input);
        List<ReliefId> reliefByCell = readIndexed(input, layout.biomeByCell().size(), "relief").stream().map(ReliefId::parse).toList();
        int spawnCell = input.readInt();
        return new WorldMap(layout, readRaster(input), reliefByCell, spawnCell);
    }

    private static WorldLayout readLayout(DataInputStream input) throws IOException {
        int radius = input.readInt();
        if (radius < 0 || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("radius " + radius + " is outside 0.." + MAX_RADIUS);
        }
        List<BiomeId> biomeByCell = readIndexed(input, HexLattice.cellCount(radius), "biome").stream().map(BiomeId::parse).toList();
        return new WorldLayout(radius, biomeByCell);
    }

    /** {@code kind} names what the names are in error messages. */
    private static List<String> readIndexed(DataInputStream input, int cellCount, String kind) throws IOException {
        int nameCount = input.readInt();
        List<String> names = new ArrayList<>();
        for (int index = 0; index < nameCount; index++) {
            names.add(input.readUTF());
        }
        List<String> nameByCell = new ArrayList<>(cellCount);
        for (int cell = 0; cell < cellCount; cell++) {
            nameByCell.add(nameOfCell(names, input.readInt(), cell, kind));
        }
        return nameByCell;
    }

    private static String nameOfCell(List<String> names, int index, int cell, String kind) {
        if (index < 0 || index >= names.size()) {
            throw new IllegalArgumentException("hex " + cell + " names " + kind + " " + index + " of " + names.size());
        }
        return names.get(index);
    }

    private static CellRaster readRaster(DataInputStream input) throws IOException {
        int minQuartX = input.readInt();
        int minQuartZ = input.readInt();
        int widthQuarts = input.readInt();
        int depthQuarts = input.readInt();
        long sampleCount = sampleCount(widthQuarts, depthQuarts);
        if (widthQuarts <= 0 || depthQuarts <= 0 || sampleCount > MAX_RASTER_SAMPLES) {
            throw new IllegalArgumentException("raster of " + widthQuarts + " x " + depthQuarts + " quarts, outside 1.." + MAX_RASTER_SAMPLES + " quarts");
        }
        int[] cells = new int[(int) sampleCount];
        boolean[] insideMap = new boolean[(int) sampleCount];
        for (int sample = 0; sample < sampleCount; sample++) {
            readSample(input, cells, insideMap, sample);
        }
        return CellRaster.of(minQuartX, minQuartZ, widthQuarts, depthQuarts, cells, insideMap);
    }

    private static void readSample(DataInputStream input, int[] cells, boolean[] insideMap, int sample) throws IOException {
        cells[sample] = input.readInt();
        insideMap[sample] = input.readBoolean();
    }

    private static long sampleCount(int widthQuarts, int depthQuarts) {
        return (long) widthQuarts * depthQuarts;
    }

    private static IllegalStateException damaged(String sourceName, String reason) {
        return new IllegalStateException(sourceName + " is damaged: " + reason + "; restore it from a backup, or create a new world");
    }
}
