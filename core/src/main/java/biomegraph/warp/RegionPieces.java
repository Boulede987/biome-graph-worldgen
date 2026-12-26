package biomegraph.warp;

import java.util.Arrays;

import biomegraph.layout.LayoutRegions;

/**
 * A raster's samples labelled by layout region and cut into pieces, 4-neighbour connected as blocks
 * touch. Samples whose bent point lies beyond the map count as one extra region, the outside.
 */
final class RegionPieces {

    static final int NO_SAMPLE = -1;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final CellRaster raster;
    private final int outside;
    private final int[] regionOfSample;
    private final int[] pieceOfSample;
    /** Every sample once, each piece's samples together. */
    private final int[] order;
    private final int[] pieceFirst;
    private final int pieceCount;
    private final int[] largestPieceOfRegion;

    private RegionPieces(CellRaster raster, LayoutRegions regions) {
        this.raster = raster;
        this.outside = regions.regionCount();
        int samples = raster.sampleCount();
        this.regionOfSample = new int[samples];
        this.pieceOfSample = new int[samples];
        this.order = new int[samples];
        this.pieceFirst = new int[samples + 1];
        this.largestPieceOfRegion = new int[outside + 1];
        for (int sample = 0; sample < samples; sample++) {
            regionOfSample[sample] = raster.isInsideMap(sample) ? regions.regionOf(raster.cellOfSample(sample)) : outside;
        }
        Arrays.fill(pieceOfSample, NO_SAMPLE);
        Arrays.fill(largestPieceOfRegion, NO_SAMPLE);
        this.pieceCount = labelAll();
    }

    static RegionPieces of(CellRaster raster, LayoutRegions regions) {
        return new RegionPieces(raster, regions);
    }

    CellRaster raster() {
        return raster;
    }

    int outside() {
        return outside;
    }

    int regionOf(int sample) {
        return regionOfSample[sample];
    }

    int pieceOf(int sample) {
        return pieceOfSample[sample];
    }

    int pieceCount() {
        return pieceCount;
    }

    int pieceSize(int piece) {
        return pieceFirst[piece + 1] - pieceFirst[piece];
    }

    /** Sample {@code index} of the piece, {@code 0 <= index < pieceSize(piece)}. */
    int member(int piece, int index) {
        return order[pieceFirst[piece] + index];
    }

    int regionOfPiece(int piece) {
        return regionOfSample[member(piece, 0)];
    }

    /** The region's largest piece, the first labelled among equals. */
    boolean isLargestOfItsRegion(int piece) {
        return largestPieceOfRegion[regionOfPiece(piece)] == piece;
    }

    /** The 4 neighbouring samples, {@link #NO_SAMPLE} beyond the raster's edge. */
    int[] neighbours(int sample) {
        int column = sample % raster.widthQuarts();
        int row = sample / raster.widthQuarts();
        int[] neighbours = new int[STEPS.length];
        for (int step = 0; step < STEPS.length; step++) {
            neighbours[step] = neighbourAt(column + STEPS[step][0], row + STEPS[step][1]);
        }
        return neighbours;
    }

    private int neighbourAt(int column, int row) {
        boolean inRaster = column >= 0 && row >= 0 && column < raster.widthQuarts() && row < raster.depthQuarts();
        return inRaster ? raster.sample(column, row) : NO_SAMPLE;
    }

    private int labelAll() {
        int pieces = 0;
        int labelled = 0;
        for (int sample = 0; sample < pieceOfSample.length; sample++) {
            if (pieceOfSample[sample] == NO_SAMPLE) {
                pieceFirst[pieces] = labelled;
                labelled = label(sample, pieces, labelled);
                pieceFirst[pieces + 1] = labelled;
                keepIfLargest(pieces);
                pieces++;
            }
        }
        return pieces;
    }

    private void keepIfLargest(int piece) {
        int region = regionOfPiece(piece);
        int largest = largestPieceOfRegion[region];
        if (largest == NO_SAMPLE || pieceSize(piece) > pieceSize(largest)) {
            largestPieceOfRegion[region] = piece;
        }
    }

    /** Breadth-first from {@code start}, appending to {@link #order} from {@code next}; returns the next free slot. */
    private int label(int start, int piece, int next) {
        int end = next;
        order[end++] = start;
        pieceOfSample[start] = piece;
        for (int read = next; read < end; read++) {
            end = labelNeighbours(order[read], regionOfSample[start], piece, end);
        }
        return end;
    }

    private int labelNeighbours(int sample, int region, int piece, int end) {
        int next = end;
        for (int neighbour : neighbours(sample)) {
            if (neighbour != NO_SAMPLE && pieceOfSample[neighbour] == NO_SAMPLE && regionOfSample[neighbour] == region) {
                pieceOfSample[neighbour] = piece;
                order[next++] = neighbour;
            }
        }
        return next;
    }
}
