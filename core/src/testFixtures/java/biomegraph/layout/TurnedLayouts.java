package biomegraph.layout;

import java.util.ArrayList;
import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.hex.HexSymmetry;

/**
 * A world turned or mirrored as a whole. Adjacency, region sizes, shapes and the rim are kept, so
 * under a graph the world satisfies the turned world does too. Orientation 0 gives the world back.
 */
public final class TurnedLayouts {

    private TurnedLayouts() {
    }

    public static WorldLayout turned(WorldLayout world, int orientation) {
        HexLattice lattice = HexLattice.of(world.radius());
        if (world.biomeByCell().size() != lattice.cellCount()) {
            throw new IllegalArgumentException("a radius-" + world.radius() + " world needs " + lattice.cellCount() + " hexes, got "
                + world.biomeByCell().size());
        }
        int[] landingOfCell = HexSymmetry.wholeMap(lattice, orientation);
        List<BiomeId> turnedBiomes = new ArrayList<>(world.biomeByCell());
        for (int cell = 0; cell < landingOfCell.length; cell++) {
            turnedBiomes.set(landingOfCell[cell], world.biomeByCell().get(cell));
        }
        return new WorldLayout(world.radius(), turnedBiomes);
    }
}
