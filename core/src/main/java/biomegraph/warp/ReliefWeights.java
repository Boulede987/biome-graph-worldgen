package biomegraph.warp;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import biomegraph.graph.ReliefId;

/**
 * What each relief gives a block column. Weight: its own relief fully, each other relief by a smooth
 * falloff over that relief's blend width, normalised to sum to 1; two reliefs meeting weigh half each
 * at their border, a width of 0 gives a step. Squash: a rising relief is sampled vertically squashed
 * toward the base height of the neighbours it rises out of, and is fully itself at its rise distance
 * inward, so a mountain keeps its own shape at a smaller height near its edge. At the border of a
 * relief that does not rise it is all but flat; at the border of a lower rising relief its scale is the
 * ratio of their height scales, so there both stand as tall as unstretched. The base is the neighbours'
 * base heights weighted by their closeness, so it stays continuous where two neighbours meet; where none
 * is within the rise distance the scale is 1 and the base unused.
 */
public final class ReliefWeights {

    /** Near the border a rising relief is all but flat; 0 would divide by zero. */
    static final double MIN_SCALE = 0.02;
    private static final double UNSQUASHED = 1;
    /** An unsquashed relief reads its own height, whatever the base. */
    private static final double UNUSED_BASE = 0;

    private final WorldMap map;
    private final List<ReliefId> order;
    private final ReliefBlending[] blending;
    private final ReliefDistances distances;
    /** Indices, in {@code order}, of the reliefs on the map; the rest never weigh. */
    private final int[] mapReliefs;
    /** Per relief in {@code order}, the indices of the map reliefs it rises out of. */
    private final int[][] lowerReliefs;

    /** {@code blending} must hold every relief of {@code order}; results come back in {@code order}. */
    public ReliefWeights(WorldMap map, List<ReliefId> order, Map<ReliefId, ReliefBlending> blending) {
        this.map = map;
        if (Set.copyOf(order).size() != order.size()) {
            throw new IllegalArgumentException("the reliefs to weigh list one twice: " + order);
        }
        this.order = List.copyOf(order);
        this.blending = order.stream().map(relief -> blendingOf(blending, relief)).toArray(ReliefBlending[]::new);
        List<ReliefId> onMap = map.reliefs();
        this.mapReliefs = onMap.stream().mapToInt(this::indexOf).toArray();
        this.lowerReliefs = new int[order.size()][];
        for (int relief = 0; relief < order.size(); relief++) {
            this.lowerReliefs[relief] = lowerReliefsOf(relief);
        }
        this.distances = ReliefDistances.of(map, Set.copyOf(onMap));
    }

    private int[] lowerReliefsOf(int relief) {
        ReliefBlending own = blending[relief];
        return Arrays.stream(mapReliefs).filter(index -> own.risesOutOf(blending[index])).toArray();
    }

    public List<ReliefId> order() {
        return order;
    }

    /** Fills {@code column}, made for {@code order().size()} reliefs. */
    public void at(int blockX, int blockZ, ReliefColumn column) {
        if (column.reliefCount() != order.size()) {
            throw new IllegalArgumentException("the column holds " + column.reliefCount() + " reliefs, the weights " + order.size() + " " + order);
        }
        double[] nearest = nearestDistances(blockX, blockZ);
        double total = 0;
        for (int index = 0; index < order.size(); index++) {
            double weight = falloff(nearest[index], blending[index].blendBlocks());
            column.set(index, weight, UNSQUASHED, UNUSED_BASE);
            total += weight;
        }
        for (int index : mapReliefs) {
            if (blending[index].rises()) {
                setSquash(column, index, nearest);
            }
        }
        column.normaliseWeights(total);
    }

    private void setSquash(ReliefColumn column, int relief, double[] nearest) {
        int rise = blending[relief].riseBlocks();
        double scale = UNSQUASHED;
        double closenessTotal = 0;
        double weightedBase = 0;
        for (int lower : lowerReliefs[relief]) {
            double closeness = falloff(nearest[lower], rise);
            double borderScale = borderScale(blending[relief], blending[lower]);
            scale = Math.min(scale, borderScale + (1 - borderScale) * (1 - closeness));
            closenessTotal += closeness;
            weightedBase += closeness * blending[lower].baseHeight();
        }
        if (closenessTotal == 0) {
            return;
        }
        column.set(relief, column.weight(relief), scale, weightedBase / closenessTotal);
    }

    /** The scale a rising relief has right at the border of a lower neighbour. */
    private static double borderScale(ReliefBlending rising, ReliefBlending lower) {
        return lower.rises() ? Math.max(MIN_SCALE, lower.heightScale() / rising.heightScale()) : MIN_SCALE;
    }

    private double[] nearestDistances(int blockX, int blockZ) {
        double[] nearest = new double[order.size()];
        Arrays.fill(nearest, Double.POSITIVE_INFINITY);
        for (int index : mapReliefs) {
            nearest[index] = distances.blocksTo(order.get(index), blockX, blockZ);
        }
        nearest[indexOf(map.reliefAtBlock(blockX, blockZ))] = 0;
        return nearest;
    }

    /** Smoothstep 3t² - 2t³ from 1 at the relief's edge to 0 at the width; a width of 0 gives a step. */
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

    private static ReliefBlending blendingOf(Map<ReliefId, ReliefBlending> blending, ReliefId relief) {
        ReliefBlending found = blending.get(relief);
        if (found == null) {
            throw new IllegalArgumentException("no blending given for relief " + relief + "; given for " + blending.keySet());
        }
        return found;
    }
}
