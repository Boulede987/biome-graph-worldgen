package biomegraph.warp;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * The hex cell every 4-block quart reads once borders are bent, over the map and a margin around it
 * wide enough that every point bent into the map lies inside. Also whether that read point lies in
 * the map or beyond it (where the rim hex repeats). A {@link WorldMap} keeps it, so chunks look their
 * cells up here instead of bending again.
 */
public final class CellRaster {

    public static final int QUART_BLOCKS = 4;
    public static final int QUART_AREA_BLOCKS = QUART_BLOCKS * QUART_BLOCKS;
    /** Each quart takes the hex at its centre, as Minecraft samples biomes once per quart. */
    private static final int QUART_CENTRE_OFFSET = 2;
    private static final String HASH = "SHA-256";
    /** Bounds hashed ahead of the samples: min quart x, min quart z, width, depth. */
    private static final int HEADER_INTS = 4;

    private final int minQuartX;
    private final int minQuartZ;
    private final int widthQuarts;
    private final int depthQuarts;
    private final int[] cells;
    private final boolean[] insideMap;

    CellRaster(int minQuartX, int minQuartZ, int widthQuarts, int depthQuarts, int[] cells, boolean[] insideMap) {
        if (widthQuarts <= 0 || depthQuarts <= 0) {
            throw new IllegalArgumentException("a raster needs at least one quart each way, got " + widthQuarts + " x " + depthQuarts);
        }
        if (cells.length != (long) widthQuarts * depthQuarts || insideMap.length != cells.length) {
            throw new IllegalArgumentException("a raster of " + widthQuarts + " x " + depthQuarts + " quarts needs as many samples, got " + cells.length
                + " cells and " + insideMap.length + " inside flags");
        }
        this.minQuartX = minQuartX;
        this.minQuartZ = minQuartZ;
        this.widthQuarts = widthQuarts;
        this.depthQuarts = depthQuarts;
        this.cells = cells;
        this.insideMap = insideMap;
    }

    /** A raster read back from a stored world map; the arrays are copied. */
    public static CellRaster of(int minQuartX, int minQuartZ, int widthQuarts, int depthQuarts, int[] cells, boolean[] insideMap) {
        return new CellRaster(minQuartX, minQuartZ, widthQuarts, depthQuarts, cells.clone(), insideMap.clone());
    }

    public static int quartOf(int block) {
        return Math.floorDiv(block, QUART_BLOCKS);
    }

    public static int quartCentre(int quart) {
        return quart * QUART_BLOCKS + QUART_CENTRE_OFFSET;
    }

    public boolean covers(int blockX, int blockZ) {
        int column = quartOf(blockX) - minQuartX;
        int row = quartOf(blockZ) - minQuartZ;
        return column >= 0 && column < widthQuarts && row >= 0 && row < depthQuarts;
    }

    public int cellAt(int blockX, int blockZ) {
        if (!covers(blockX, blockZ)) {
            throw new IllegalArgumentException("block " + blockX + ", " + blockZ + " lies outside the bent map's raster, quarts " + minQuartX + ".."
                + (minQuartX + widthQuarts - 1) + " by " + minQuartZ + ".." + (minQuartZ + depthQuarts - 1));
        }
        return cells[sample(quartOf(blockX) - minQuartX, quartOf(blockZ) - minQuartZ)];
    }

    /** SHA-256 of every sample, to compare bent worlds across runs and machines. */
    public String fingerprint() {
        MessageDigest digest = sha256();
        ByteBuffer header = ByteBuffer.allocate(Integer.BYTES * HEADER_INTS).putInt(minQuartX).putInt(minQuartZ).putInt(widthQuarts).putInt(depthQuarts);
        digest.update(header.array());
        ByteBuffer samples = ByteBuffer.allocate(cells.length * (Integer.BYTES + Byte.BYTES));
        for (int sample = 0; sample < cells.length; sample++) {
            putSample(samples, sample);
        }
        digest.update(samples.array());
        return HexFormat.of().formatHex(digest.digest());
    }

    public int minQuartX() {
        return minQuartX;
    }

    public int minQuartZ() {
        return minQuartZ;
    }

    public int widthQuarts() {
        return widthQuarts;
    }

    public int depthQuarts() {
        return depthQuarts;
    }

    /** The cell of the quart {@code column} quarts east and {@code row} south of the raster's north-west corner. */
    public int cellOfQuart(int column, int row) {
        return cells[sample(column, row)];
    }

    /** Whether that quart's bent point lies in the map, not in the border beyond it. */
    public boolean isInsideMapAtQuart(int column, int row) {
        return insideMap[sample(column, row)];
    }

    int sampleCount() {
        return cells.length;
    }

    int cellOfSample(int sample) {
        return cells[sample];
    }

    boolean isInsideMap(int sample) {
        return insideMap[sample];
    }

    int sample(int column, int row) {
        if (column < 0 || row < 0 || column >= widthQuarts || row >= depthQuarts) {
            throw new IllegalArgumentException("quart " + column + ", " + row + " lies outside a raster of " + widthQuarts + " x " + depthQuarts + " quarts");
        }
        return row * widthQuarts + column;
    }

    private void putSample(ByteBuffer samples, int sample) {
        samples.putInt(cells[sample]).put((byte) (insideMap[sample] ? 1 : 0));
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance(HASH);
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(HASH + " is required by every Java runtime", missing);
        }
    }
}
