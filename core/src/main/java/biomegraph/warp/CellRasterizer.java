package biomegraph.warp;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import biomegraph.hex.HexBlockMapping;

/**
 * Samples the shaped map at every quart centre: the jittered hex under the quart's bent point, the
 * unjittered rim mapping beyond the drawn hexes. Rows split over threads; each sample depends only on its own point.
 */
final class CellRasterizer {

    /** One quart beyond the farthest a map hex can reach once bent and jittered, so the raster edge reads only the border. */
    private static final int MARGIN_QUARTS = 1;

    private CellRasterizer() {
    }

    static CellRaster render(HexBlockMapping mapping, BorderWarp warp, JitteredHexes hexes, int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("rendering needs at least one thread, got " + threads);
        }
        int marginQuarts = (int) Math.ceil((warp.maximumDisplacementBlocks() + hexes.reachBeyondMapBlocks()) / CellRaster.QUART_BLOCKS) + MARGIN_QUARTS;
        int minQuartX = CellRaster.quartOf((int) -Math.ceil(mapping.extentXBlocks())) - marginQuarts;
        int minQuartZ = CellRaster.quartOf((int) -Math.ceil(mapping.extentZBlocks())) - marginQuarts;
        int widthQuarts = 2 * (-minQuartX) + 1;
        int depthQuarts = 2 * (-minQuartZ) + 1;
        int[] cells = new int[widthQuarts * depthQuarts];
        boolean[] insideMap = new boolean[cells.length];
        RowSampler sampler = new RowSampler(mapping, warp, hexes, minQuartX, minQuartZ, widthQuarts, cells, insideMap);
        runRows(sampler, depthQuarts, threads);
        return new CellRaster(minQuartX, minQuartZ, widthQuarts, depthQuarts, cells, insideMap);
    }

    private static void runRows(RowSampler sampler, int depthQuarts, int threads) {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> bands = new ArrayList<>();
            for (int thread = 0; thread < threads; thread++) {
                int firstRow = thread;
                bands.add(pool.submit(() -> sampler.sampleRows(firstRow, depthQuarts, threads)));
            }
            awaitAll(bands);
        } finally {
            pool.shutdownNow();
        }
    }

    private static void awaitAll(List<Future<?>> bands) {
        for (Future<?> band : bands) {
            await(band);
        }
    }

    private static void await(Future<?> band) {
        try {
            band.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("rendering the shaped map was interrupted", interrupted);
        } catch (ExecutionException failed) {
            throw new IllegalStateException("rendering the shaped map failed: " + failed.getCause(), failed.getCause());
        }
    }

    /** Rows {@code first, first + stride, ...}: interleaved, so threads share the slow middle rows evenly. */
    private record RowSampler(HexBlockMapping mapping, BorderWarp warp, JitteredHexes hexes, int minQuartX, int minQuartZ, int widthQuarts, int[] cells, boolean[] insideMap) {

        void sampleRows(int first, int depthQuarts, int stride) {
            for (int row = first; row < depthQuarts; row += stride) {
                sampleRow(row);
            }
        }

        private void sampleRow(int row) {
            int blockZ = CellRaster.quartCentre(minQuartZ + row);
            for (int column = 0; column < widthQuarts; column++) {
                sampleQuart(row * widthQuarts + column, CellRaster.quartCentre(minQuartX + column), blockZ);
            }
        }

        private void sampleQuart(int sample, int blockX, int blockZ) {
            BentPoint bent = warp.bentPoint(blockX, blockZ);
            int drawn = hexes.sampleAt(bent.blockX(), bent.blockZ());
            if (drawn == JitteredHexes.NOT_DRAWN && mapping.isInsideMap(bent.blockX(), bent.blockZ())) {
                throw new IllegalStateException("quart centre (" + blockX + ", " + blockZ + ") bends to (" + bent.blockX() + ", " + bent.blockZ()
                    + "), inside the map but beyond every drawn hex");
            }
            boolean inMapHex = drawn != JitteredHexes.NOT_DRAWN && hexes.isInsideMap(drawn);
            cells[sample] = inMapHex ? hexes.cellOfSample(drawn) : mapping.rimCellAt(bent.blockX(), bent.blockZ());
            insideMap[sample] = inMapHex;
        }
    }
}
