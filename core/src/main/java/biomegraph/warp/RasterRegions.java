package biomegraph.warp;

import java.util.Map;
import java.util.TreeMap;

/**
 * How the layout's regions came out on the bent raster: samples and connected pieces per region
 * (see {@link RegionPieces}), and quart edges shared by each pair of regions, the outside included.
 */
final class RasterRegions {

    record RegionPair(int low, int high) implements Comparable<RegionPair> {

        @Override
        public int compareTo(RegionPair other) {
            return low != other.low ? Integer.compare(low, other.low) : Integer.compare(high, other.high);
        }
    }

    private final int outside;
    private final int[] samplesPerRegion;
    private final int[] piecesPerRegion;
    private final Map<RegionPair, Integer> sharedQuartEdges;

    private RasterRegions(int outside, int[] samplesPerRegion, int[] piecesPerRegion, Map<RegionPair, Integer> sharedQuartEdges) {
        this.outside = outside;
        this.samplesPerRegion = samplesPerRegion;
        this.piecesPerRegion = piecesPerRegion;
        this.sharedQuartEdges = sharedQuartEdges;
    }

    static RasterRegions of(RegionPieces pieces) {
        CellRaster raster = pieces.raster();
        int outside = pieces.outside();
        int[] samplesPerRegion = new int[outside];
        int[] piecesPerRegion = new int[outside];
        for (int piece = 0; piece < pieces.pieceCount(); piece++) {
            countPiece(pieces, piece, samplesPerRegion, piecesPerRegion);
        }
        Map<RegionPair, Integer> sharedQuartEdges = new TreeMap<>();
        for (int row = 0; row < raster.depthQuarts(); row++) {
            tallyRow(raster, pieces, row, sharedQuartEdges);
        }
        return new RasterRegions(outside, samplesPerRegion, piecesPerRegion, sharedQuartEdges);
    }

    private static void countPiece(RegionPieces pieces, int piece, int[] samplesPerRegion, int[] piecesPerRegion) {
        int region = pieces.regionOfPiece(piece);
        if (region != pieces.outside()) {
            samplesPerRegion[region] += pieces.pieceSize(piece);
            piecesPerRegion[region]++;
        }
    }

    /** Every right and lower neighbour pair of the row: tallies the edges between regions. */
    private static void tallyRow(CellRaster raster, RegionPieces pieces, int row, Map<RegionPair, Integer> sharedQuartEdges) {
        for (int column = 0; column < raster.widthQuarts(); column++) {
            int sample = raster.sample(column, row);
            if (column + 1 < raster.widthQuarts()) {
                tallyPair(pieces.regionOf(sample), pieces.regionOf(raster.sample(column + 1, row)), sharedQuartEdges);
            }
            if (row + 1 < raster.depthQuarts()) {
                tallyPair(pieces.regionOf(sample), pieces.regionOf(raster.sample(column, row + 1)), sharedQuartEdges);
            }
        }
    }

    private static void tallyPair(int first, int second, Map<RegionPair, Integer> sharedQuartEdges) {
        if (first != second) {
            sharedQuartEdges.merge(new RegionPair(Math.min(first, second), Math.max(first, second)), 1, Integer::sum);
        }
    }

    int outside() {
        return outside;
    }

    int samples(int region) {
        return samplesPerRegion[region];
    }

    int pieces(int region) {
        return piecesPerRegion[region];
    }

    /** Quart edges the region shares with other regions and the border. */
    int borderQuartEdges(int region) {
        int edges = 0;
        for (Map.Entry<RegionPair, Integer> shared : sharedQuartEdges.entrySet()) {
            boolean touches = shared.getKey().low() == region || shared.getKey().high() == region;
            edges += touches ? shared.getValue() : 0;
        }
        return edges;
    }

    /** In region order, so violations come out the same every run. */
    Map<RegionPair, Integer> sharedQuartEdges() {
        return sharedQuartEdges;
    }
}
