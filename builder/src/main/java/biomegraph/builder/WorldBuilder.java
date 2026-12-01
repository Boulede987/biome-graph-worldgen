package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** One seed, one attempt: region plan, seed placement, region growth, local repair, then the independent validator. */
public final class WorldBuilder {

    public BuildResult build(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionPlan plan = RegionPlan.draw(graph, lattice.cellCount(), settings.copyFill(), random);
        Partition partition = new Partition(graph, lattice, plan);
        int placementConflicts = SeedPlacement.place(partition, random, settings.placementSteps());
        RegionGrowth.grow(partition, random);
        long costAfterGrowth = DefectCost.total(partition);
        boolean repaired = LocalRepair.repair(partition, random, settings.repairSteps());
        BuildStats stats = new BuildStats(placementConflicts, costAfterGrowth, DefectCost.total(partition), plan.regionsPerBiome(graph.biomes().size()));
        if (partition.unclaimedCount() > 0) {
            return new Failed(partition.unclaimedCount(), List.of(), stats);
        }
        WorldLayout layout = partition.toLayout();
        List<LayoutViolation> violations = LayoutValidator.violations(graph, layout);
        if (repaired && !violations.isEmpty()) {
            throw new IllegalStateException("repair reached zero cost but the validator rejects the world (seed " + seed + ", radius "
                + lattice.radius() + "): " + violations);
        }
        return violations.isEmpty() ? new Built(layout, stats) : new Failed(0, violations, stats);
    }
}
