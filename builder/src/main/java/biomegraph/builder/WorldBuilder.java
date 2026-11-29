package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** One seed, one attempt: seed placement, region growth, local repair, then the independent validator. */
public final class WorldBuilder {

    public BuildResult build(HexGraph graph, HexLattice lattice, long seed, BuildBudget budget) {
        SplittableRandom random = new SplittableRandom(seed);
        Partition partition = new Partition(graph, lattice);
        int placementConflicts = SeedPlacement.place(partition, random, budget.placementSteps());
        RegionGrowth.grow(partition, random);
        long costAfterGrowth = DefectCost.total(partition);
        boolean repaired = LocalRepair.repair(partition, random, budget.repairSteps());
        BuildStats stats = new BuildStats(placementConflicts, costAfterGrowth, DefectCost.total(partition));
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
