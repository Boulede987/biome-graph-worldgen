package biomegraph.warp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;

/**
 * Every hex's outline with its corners moved and its sides made wavy, for the map's hexes and one ring
 * of border hexes around it. Corners and sides are keyed by position, so the hexes sharing one see the
 * same points. Each outline keeps the area of a hexagon: waves add none, and the area moved corners
 * shift is traded back across sides (see {@link AreaBalance}). Outlines of neighbours can still overlap
 * by a few grid samples where a moved corner meets a bump (see {@link JitteredHexes}).
 *
 * <p>Corner positions are whole numbers of half hex widths across and half side lengths down, exact
 * for every hex that shares the corner.
 */
final class EdgeJitter {

    private static final long CORNER_SALT = 0x3C6E_F372_FE94_F82BL;
    private static final long SIDE_SALT = 0xA54F_F53A_5F1D_36F1L;
    private static final long MIX = 0x9E37_79B9_7F4A_7C15L;
    private static final int SIDES = 6;
    /** Pointy-top corners at 30 + 60k degrees, in half widths across and half sides down. */
    private static final int[][] CORNER_STEPS = {{1, 1}, {0, 2}, {-1, 1}, {-1, -1}, {0, -2}, {1, -1}};
    private static final int ROW_HALF_SIDES = 3;
    private static final int HALVES = 2;
    private static final int KEY_SHIFT = 32;
    private static final long LOW_BITS = 0xFFFF_FFFFL;

    private record Corner(int across, int down) {

        long key() {
            return ((long) across << KEY_SHIFT) ^ (down & LOW_BITS);
        }
    }

    private record SideKey(long low, long high) {
    }

    private final long seed;
    private final JitterSettings settings;
    private final HexBlockMapping mapping;
    private final HexLattice lattice;
    private final Map<SideKey, WavySide> sides = new HashMap<>();
    private double[] potentials;

    private EdgeJitter(long seed, JitterSettings settings, HexBlockMapping mapping) {
        this.seed = seed;
        this.settings = settings;
        this.mapping = mapping;
        this.lattice = HexLattice.of(mapping.radius());
    }

    static List<HexOutline> outlines(long seed, JitterSettings settings, HexBlockMapping mapping) {
        if (settings.cornerMoveBlocks() >= mapping.hexSideBlocks() / HALVES) {
            throw new IllegalArgumentException("corners may move less than half a side (" + mapping.hexSideBlocks() / HALVES + " blocks), got "
                + settings.cornerMoveBlocks());
        }
        return new EdgeJitter(seed, settings, mapping).build();
    }

    private List<HexOutline> build() {
        potentials = AreaBalance.potentials(lattice, cornerImbalances());
        int ring = lattice.radius() + 1;
        List<HexOutline> outlines = new ArrayList<>();
        for (int row = -ring; row <= ring; row++) {
            addRow(outlines, row, ring);
        }
        return outlines;
    }

    private void addRow(List<HexOutline> outlines, int row, int ring) {
        for (int column = -ring; column <= ring; column++) {
            if (HexLattice.steps(column, row) <= ring) {
                outlines.add(outline(column, row));
            }
        }
    }

    /** Area each map hex gains from its moved corners, straight sides between them. */
    private double[] cornerImbalances() {
        double[] imbalance = new double[lattice.cellCount()];
        for (int row = -lattice.radius(); row <= lattice.radius(); row++) {
            for (int column = -lattice.radius(); column <= lattice.radius(); column++) {
                addImbalance(imbalance, column, row);
            }
        }
        return imbalance;
    }

    private void addImbalance(double[] imbalance, int column, int row) {
        if (HexLattice.steps(column, row) > lattice.radius()) {
            return;
        }
        double[] movedX = new double[SIDES];
        double[] movedZ = new double[SIDES];
        double[] plainX = new double[SIDES];
        double[] plainZ = new double[SIDES];
        for (int index = 0; index < SIDES; index++) {
            Corner corner = corner(column, row, index);
            BentPoint moved = moved(corner);
            movedX[index] = moved.blockX();
            movedZ[index] = moved.blockZ();
            plainX[index] = plainX(corner);
            plainZ[index] = plainZ(corner);
        }
        imbalance[lattice.cellAt(column, row)] = Math.abs(signedArea(movedX, movedZ)) - Math.abs(signedArea(plainX, plainZ));
    }

    private HexOutline outline(int column, int row) {
        List<double[]> points = new ArrayList<>();
        for (int index = 0; index < SIDES; index++) {
            appendSide(points, column, row, index);
        }
        double[] blockX = new double[points.size()];
        double[] blockZ = new double[points.size()];
        for (int point = 0; point < points.size(); point++) {
            blockX[point] = points.get(point)[0];
            blockZ[point] = points.get(point)[1];
        }
        boolean insideMap = HexLattice.steps(column, row) <= lattice.radius();
        return new HexOutline(insideMap ? lattice.cellAt(column, row) : HexOutline.BORDER, blockX, blockZ);
    }

    /** Side {@code index} from its first corner up to, not including, its last: the next side starts there. */
    private void appendSide(List<double[]> points, int column, int row, int index) {
        Corner from = corner(column, row, index);
        Corner to = corner(column, row, (index + 1) % SIDES);
        boolean forward = from.key() < to.key();
        // side k runs from the corner at 30 + 60k degrees to the next: its neighbour lies at 60(k + 1)
        int[] across = HexLattice.stepAt(index + 1);
        WavySide side = side(forward ? from : to, forward ? to : from, column, row, column + across[0], row + across[1]);
        int count = side.pointCount();
        for (int step = 0; step < count - 1; step++) {
            int point = forward ? step : count - 1 - step;
            points.add(new double[] {side.blockX(point), side.blockZ(point)});
        }
    }

    private WavySide side(Corner low, Corner high, int column, int row, int otherColumn, int otherRow) {
        return sides.computeIfAbsent(new SideKey(low.key(), high.key()), key -> wavySide(low, high, column, row, otherColumn, otherRow));
    }

    private WavySide wavySide(Corner low, Corner high, int column, int row, int otherColumn, int otherRow) {
        BentPoint start = moved(low);
        BentPoint end = moved(high);
        boolean firstOnNormalSide = onNormalSide(start, end, mapping.centreXBlocks(column, row), mapping.centreZBlocks(row));
        double normalSidePotential = firstOnNormalSide ? potential(column, row) : potential(otherColumn, otherRow);
        double otherSidePotential = firstOnNormalSide ? potential(otherColumn, otherRow) : potential(column, row);
        SplittableRandom random = new SplittableRandom(mixed(SIDE_SALT, low.key() * MIX + high.key()));
        return WavySide.between(start, end, settings, random, normalSidePotential - otherSidePotential);
    }

    /** Normal = chord turned to (-z, x), as {@link WavySide} pushes. */
    private static boolean onNormalSide(BentPoint start, BentPoint end, double pointX, double pointZ) {
        double chordX = end.blockX() - start.blockX();
        double chordZ = end.blockZ() - start.blockZ();
        return -chordZ * (pointX - start.blockX()) + chordX * (pointZ - start.blockZ()) > 0;
    }

    /** Hexes beyond the map are held at 0: border takes any difference. */
    private double potential(int column, int row) {
        return HexLattice.steps(column, row) <= lattice.radius() ? potentials[lattice.cellAt(column, row)] : 0;
    }

    private BentPoint moved(Corner corner) {
        SplittableRandom random = new SplittableRandom(mixed(CORNER_SALT, corner.key()));
        double angle = 2 * Math.PI * random.nextDouble();
        double distance = settings.cornerMoveBlocks() * Math.sqrt(random.nextDouble());
        return new BentPoint(plainX(corner) + distance * Math.cos(angle), plainZ(corner) + distance * Math.sin(angle));
    }

    private long mixed(long salt, long key) {
        return (seed * MIX) ^ salt ^ (key * MIX * MIX);
    }

    private static Corner corner(int column, int row, int index) {
        return new Corner(HALVES * column + row + CORNER_STEPS[index][0], ROW_HALF_SIDES * row + CORNER_STEPS[index][1]);
    }

    private double plainX(Corner corner) {
        return corner.across() * mapping.hexWidthBlocks() / (double) HALVES;
    }

    private double plainZ(Corner corner) {
        return corner.down() * mapping.hexSideBlocks() / HALVES;
    }

    private static double signedArea(double[] blockX, double[] blockZ) {
        double twice = 0;
        for (int index = 0; index < blockX.length; index++) {
            int next = (index + 1) % blockX.length;
            twice += blockX[index] * blockZ[next] - blockX[next] * blockZ[index];
        }
        return twice / HALVES;
    }
}
