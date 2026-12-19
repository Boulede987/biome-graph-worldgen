package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.hex.HexSymmetry;
import biomegraph.layout.WorldLayout;

/** A disc of the map turned or mirrored about its centre; the rest of the map stays. */
final class DiscMoveStep implements VarietyStep {

    /** Orientation 0 leaves the disc as it is. */
    private static final int FIRST_CHANGING_ORIENTATION = 1;
    private static final int MAP_CENTRE_COLUMN = 0;
    private static final int MAP_CENTRE_ROW = 0;

    private final int discRadius;

    DiscMoveStep(int discRadius) {
        if (discRadius < 1) {
            throw new IllegalArgumentException("a disc needs a radius of at least 1, got " + discRadius);
        }
        this.discRadius = discRadius;
    }

    @Override
    public WorldLayout apply(WorldLayout world, SplittableRandom random) {
        if (discRadius > world.radius()) {
            throw new IllegalArgumentException("a radius-" + discRadius + " disc does not fit in a radius-" + world.radius() + " world");
        }
        HexLattice lattice = HexLattice.of(world.radius());
        int centre = centreWithin(lattice, world.radius() - discRadius, random);
        int orientation = FIRST_CHANGING_ORIENTATION + random.nextInt(HexSymmetry.ORIENTATIONS - FIRST_CHANGING_ORIENTATION);
        List<BiomeId> moved = new ArrayList<>(world.biomeByCell());
        for (int cell = 0; cell < moved.size(); cell++) {
            if (lattice.distance(cell, centre) <= discRadius) {
                moved.set(HexSymmetry.orient(lattice, cell, centre, orientation), world.biomeByCell().get(cell));
            }
        }
        return new WorldLayout(world.radius(), moved);
    }

    /** A cell at most {@code reach} from the map centre, so the whole disc lies on the map. */
    private static int centreWithin(HexLattice lattice, int reach, SplittableRandom random) {
        int mapCentre = lattice.cellAt(MAP_CENTRE_COLUMN, MAP_CENTRE_ROW);
        List<Integer> candidates = new ArrayList<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (lattice.distance(cell, mapCentre) <= reach) {
                candidates.add(cell);
            }
        }
        return candidates.get(random.nextInt(candidates.size()));
    }
}
