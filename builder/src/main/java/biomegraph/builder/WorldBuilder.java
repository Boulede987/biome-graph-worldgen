package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * One seed, one attempt: annealing over a map where every hex always holds a biome, started from
 * an open map (build) or from a world that was valid before an edit (repair), then the independent
 * validator. A map can be valid at a cost above zero: two touching regions of one biome cost, but
 * the validator sees them as one region, which may meet every rule.
 */
public final class WorldBuilder {

    private static final BooleanSupplier ON_INTERRUPT = () -> Thread.currentThread().isInterrupted();

    public BuildResult build(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings) {
        return build(graph, lattice, seed, settings, ON_INTERRUPT);
    }

    public BuildResult repair(HexGraph graph, WorldLayout start, long seed, BuildSettings settings) {
        return repair(graph, start, seed, settings, ON_INTERRUPT);
    }

    /** Stops early, keeping the best map so far, once the condition holds. */
    BuildResult build(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings, BooleanSupplier stop) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionMap map = RegionMap.open(graph, lattice, random);
        return search(graph, map, random, settings, stop, "build seed " + seed + ", radius " + lattice.radius());
    }

    /** Stops early, keeping the best map so far, once the condition holds. */
    BuildResult repair(HexGraph graph, WorldLayout start, long seed, BuildSettings settings, BooleanSupplier stop) {
        RegionMap map = RegionMap.of(graph, DeletedBiomeReplacement.replace(graph, start));
        return search(graph, map, new SplittableRandom(seed), settings, stop, "repair seed " + seed + " of world " + LayoutHash.of(start));
    }

    private static BuildResult search(HexGraph graph, RegionMap map, SplittableRandom random, BuildSettings settings, BooleanSupplier stop,
                                      String attempt) {
        long movesMade = new Annealer(map.hexCount()).run(map, random, settings, stop);
        WorldLayout layout = map.toLayout();
        List<LayoutViolation> violations = LayoutValidator.violations(graph, layout);
        if (map.cost() == 0 && !violations.isEmpty()) {
            throw new IllegalStateException("the search reached zero cost but the validator rejects the world (" + attempt + "): " + violations);
        }
        BuildStats stats = new BuildStats(map.cost(), movesMade, map.regionsPerBiome());
        return violations.isEmpty() ? new Built(layout, stats) : new Failed(violations, stats);
    }
}
