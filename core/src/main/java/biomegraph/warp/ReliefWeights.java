package biomegraph.warp;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import biomegraph.graph.ReliefId;

/**
 * How much each relief weighs at a block column: its own relief fully, and each other relief within its
 * blend width of the column by a smooth falloff with distance, normalised to sum to 1. Two reliefs
 * meeting weigh half each at their border; a width of 0 gives a step there.
 */
public final class ReliefWeights {

    /** Distance from a quart centre to its edge, so distances measure to the quart's border. */
    private static final double HALF_QUART_BLOCKS = CellRaster.QUART_BLOCKS / 2.0;
    /** Distances run from the block column's centre. */
    private static final double HALF_BLOCK = 0.5;

    private final WorldMap map;
    private final List<ReliefId> order;
    private final int[] blendBlocks;
    private final int reachQuarts;

    /** {@code blendBlocksByRelief} must hold every relief of the map; weights come back in {@code order}. */
    public ReliefWeights(WorldMap map, List<ReliefId> order, Map<ReliefId, Integer> blendBlocksByRelief) {
        this.map = map;
        this.order = List.copyOf(order);
        this.blendBlocks = order.stream().mapToInt(relief -> blendBlocksOf(blendBlocksByRelief, relief)).toArray();
        int widest = blendBlocks.length == 0 ? 0 : Arrays.stream(blendBlocks).max().getAsInt();
        this.reachQuarts = (int) Math.ceil((widest + HALF_QUART_BLOCKS) / CellRaster.QUART_BLOCKS);
        map.reliefs().forEach(this::indexOf);
    }

    /** Fills {@code weights}, one per relief in the given order. */
    public void at(int blockX, int blockZ, double[] weights) {
        double[] nearest = nearestDistances(blockX, blockZ);
        double total = 0;
        for (int index = 0; index < weights.length; index++) {
            weights[index] = falloff(nearest[index], blendBlocks[index]);
            total += weights[index];
        }
        for (int index = 0; index < weights.length; index++) {
            weights[index] /= total;
        }
    }

    public List<ReliefId> order() {
        return order;
    }

    private double[] nearestDistances(int blockX, int blockZ) {
        double[] nearest = new double[order.size()];
        Arrays.fill(nearest, Double.POSITIVE_INFINITY);
        nearest[indexOf(map.reliefAtBlock(blockX, blockZ))] = 0;
        int quartX = CellRaster.quartOf(blockX);
        int quartZ = CellRaster.quartOf(blockZ);
        for (int offsetZ = -reachQuarts; offsetZ <= reachQuarts; offsetZ++) {
            nearestInRow(blockX, blockZ, quartX, quartZ + offsetZ, nearest);
        }
        return nearest;
    }

    private void nearestInRow(int blockX, int blockZ, int quartX, int quartZ, double[] nearest) {
        for (int offsetX = -reachQuarts; offsetX <= reachQuarts; offsetX++) {
            nearestAtQuart(blockX, blockZ, quartX + offsetX, quartZ, nearest);
        }
    }

    private void nearestAtQuart(int blockX, int blockZ, int quartX, int quartZ, double[] nearest) {
        int relief = indexOf(map.reliefOfQuart(quartX - map.raster().minQuartX(), quartZ - map.raster().minQuartZ()));
        double distance = Math.max(0, Math.hypot(CellRaster.quartCentre(quartX) - (blockX + HALF_BLOCK), CellRaster.quartCentre(quartZ) - (blockZ + HALF_BLOCK))
            - HALF_QUART_BLOCKS);
        nearest[relief] = Math.min(nearest[relief], distance);
    }

    /** Smoothstep from 1 at the relief's edge to 0 at its blend width; only inside the relief when the width is 0. */
    private static double falloff(double distance, int widthBlocks) {
        if (distance == 0) {
            return 1;
        }
        if (distance >= widthBlocks) {
            return 0;
        }
        double closeness = 1 - distance / widthBlocks;
        return closeness * closeness * (3 - 2 * closeness);
    }

    private int indexOf(ReliefId relief) {
        int index = order.indexOf(relief);
        if (index < 0) {
            throw new IllegalArgumentException("the world map uses relief " + relief + ", which is not among the blended reliefs " + order);
        }
        return index;
    }

    private static int blendBlocksOf(Map<ReliefId, Integer> blendBlocksByRelief, ReliefId relief) {
        Integer width = blendBlocksByRelief.get(relief);
        if (width == null || width < 0) {
            throw new IllegalArgumentException("relief " + relief + " has no valid blend width (" + width + ")");
        }
        return width;
    }
}
