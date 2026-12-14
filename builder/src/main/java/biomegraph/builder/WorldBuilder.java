package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;

import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * One seed, one attempt: region plan, seed placement, region growth, local repair and hole filling,
 * then rounds of hole clearing while holes remain, then the independent validator.
 */
public final class WorldBuilder {

    public BuildResult build(HexGraph graph, HexLattice lattice, long seed, BuildSettings settings) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionPlan plan = RegionPlan.draw(graph, lattice.cellCount(), settings.copyFill(), random);
        Partition partition = new Partition(graph, lattice, plan);
        int placementConflicts = SeedPlacement.place(partition, random, settings.placementSteps());
        RegionGrowth.grow(partition, random);
        long costAfterGrowth = DefectCost.total(partition);
        Settled settled = settle(partition, random, settings.repairSteps());
        boolean repaired = settled.repaired();
        int addedRegions = settled.addedRegions();
        ClearingSettings clearing = settings.clearing();
        for (int round = 0; round < clearing.rounds() && partition.unclaimedCount() > 0; round++) {
            HoleClearing.clear(partition, clearing.radius());
            RegionGrowth.grow(partition, random);
            settled = settle(partition, random, clearing.repairSteps());
            repaired = settled.repaired();
            addedRegions += settled.addedRegions();
        }
        // A round's short repair can close the last hole and still leave size or shape defects.
        if (partition.unclaimedCount() == 0 && !repaired) {
            repaired = LocalRepair.repair(partition, random, settings.repairSteps());
        }
        BuildStats stats = new BuildStats(placementConflicts, addedRegions, costAfterGrowth, DefectCost.total(partition), partition.regionsPerBiome());
        if (partition.unclaimedCount() > 0) {
            return new Failed(HoleCensus.of(partition), List.of(), stats);
        }
        WorldLayout layout = partition.toLayout();
        List<LayoutViolation> violations = LayoutValidator.violations(graph, layout);
        if (repaired && !violations.isEmpty()) {
            throw new IllegalStateException("repair reached zero cost but the validator rejects the world (seed " + seed + ", radius "
                + lattice.radius() + "): " + violations);
        }
        return violations.isEmpty() ? new Built(layout, stats) : new Failed(List.of(), violations, stats);
    }

    private record Settled(boolean repaired, int addedRegions) {
    }

    /**
     * Repair closes most holes by reshaping regions; only those it leaves get new regions, then repair
     * runs again, until filling adds none (the minima budget bounds the rounds).
     */
    private static Settled settle(Partition partition, SplittableRandom random, long repairSteps) {
        boolean repaired = LocalRepair.repair(partition, random, repairSteps);
        int addedRegions = 0;
        while (partition.unclaimedCount() > 0) {
            int added = HoleFilling.fill(partition, random);
            if (added == 0) {
                break;
            }
            addedRegions += added;
            repaired = LocalRepair.repair(partition, random, repairSteps);
        }
        return new Settled(repaired, addedRegions);
    }
}
