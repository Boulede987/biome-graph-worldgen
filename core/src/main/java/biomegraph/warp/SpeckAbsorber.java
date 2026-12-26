package biomegraph.warp;

import java.util.Map;
import java.util.TreeMap;

import biomegraph.layout.LayoutRegions;

/**
 * Gives every small piece cut off a region (fewer than {@code speckQuarts} samples, not the region's
 * largest piece) to the cell most of its neighbouring samples read. Such specks come from the grid
 * cutting a wavy border's tips; the check then judges the region as the player sees it. The border
 * beyond the map counts as one region, so specks of it inside the map go too.
 *
 * <p>A speck reads only neighbours in pieces that stay, so two touching specks never trade cells; a
 * speck surrounded by specks waits for the next round, when its neighbours have joined pieces that stay.
 */
final class SpeckAbsorber {

    private final RegionPieces pieces;
    private final boolean[] speck;
    private final int speckCount;

    private SpeckAbsorber(RegionPieces pieces, int speckQuarts) {
        this.pieces = pieces;
        this.speck = new boolean[pieces.pieceCount()];
        int count = 0;
        for (int piece = 0; piece < speck.length; piece++) {
            speck[piece] = !pieces.isLargestOfItsRegion(piece) && pieces.pieceSize(piece) < speckQuarts;
            count += speck[piece] ? 1 : 0;
        }
        this.speckCount = count;
    }

    /** The cleaned raster's pieces: no specks left. */
    static RegionPieces absorb(CellRaster raster, LayoutRegions regions, int speckQuarts) {
        SpeckAbsorber round = new SpeckAbsorber(RegionPieces.of(raster, regions), speckQuarts);
        while (round.speckCount > 0) {
            round = new SpeckAbsorber(RegionPieces.of(round.absorbed(), regions), speckQuarts);
        }
        return round.pieces;
    }

    /** The raster with every speck that touches a staying piece given to it; fails when none does. */
    private CellRaster absorbed() {
        CellRaster raster = pieces.raster();
        int[] cells = new int[raster.sampleCount()];
        boolean[] insideMap = new boolean[cells.length];
        for (int sample = 0; sample < cells.length; sample++) {
            cells[sample] = raster.cellOfSample(sample);
            insideMap[sample] = raster.isInsideMap(sample);
        }
        int absorbed = 0;
        for (int piece = 0; piece < speck.length; piece++) {
            absorbed += speck[piece] && absorbPiece(piece, cells, insideMap) ? 1 : 0;
        }
        if (absorbed == 0) {
            throw new IllegalStateException(speckCount + " specks left, none touching a piece that stays; first at sample " + firstSpeckSample()
                + " of a raster " + raster.widthQuarts() + " quarts wide");
        }
        return new CellRaster(raster.minQuartX(), raster.minQuartZ(), raster.widthQuarts(), raster.depthQuarts(), cells, insideMap);
    }

    /** The piece takes the (cell, inside) its staying neighbours read most often; ties go to the lower cell, then inside. */
    private boolean absorbPiece(int piece, int[] cells, boolean[] insideMap) {
        Map<Reading, Integer> counts = new TreeMap<>();
        for (int index = 0; index < pieces.pieceSize(piece); index++) {
            countAround(pieces.member(piece, index), piece, counts);
        }
        Reading best = null;
        for (Map.Entry<Reading, Integer> reading : counts.entrySet()) {
            best = best == null || reading.getValue() > counts.get(best) ? reading.getKey() : best;
        }
        if (best == null) {
            return false;
        }
        for (int index = 0; index < pieces.pieceSize(piece); index++) {
            cells[pieces.member(piece, index)] = best.cell();
            insideMap[pieces.member(piece, index)] = best.inside();
        }
        return true;
    }

    private void countAround(int member, int piece, Map<Reading, Integer> counts) {
        CellRaster raster = pieces.raster();
        for (int neighbour : pieces.neighbours(member)) {
            boolean staying = neighbour != RegionPieces.NO_SAMPLE && pieces.pieceOf(neighbour) != piece && !speck[pieces.pieceOf(neighbour)];
            if (staying) {
                counts.merge(new Reading(raster.cellOfSample(neighbour), raster.isInsideMap(neighbour)), 1, Integer::sum);
            }
        }
    }

    private int firstSpeckSample() {
        for (int piece = 0; piece < speck.length; piece++) {
            if (speck[piece]) {
                return pieces.member(piece, 0);
            }
        }
        throw new IllegalStateException("no speck in a round counted " + speckCount);
    }

    /** Ordered lower cell first, then inside before beyond, so the first of equal counts wins ties. */
    private record Reading(int cell, boolean inside) implements Comparable<Reading> {

        @Override
        public int compareTo(Reading other) {
            return cell != other.cell ? Integer.compare(cell, other.cell) : Boolean.compare(other.inside, inside);
        }
    }
}
