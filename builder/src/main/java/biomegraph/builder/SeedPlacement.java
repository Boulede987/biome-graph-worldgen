package biomegraph.builder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexLattice;

/**
 * Stage 1: one seed cell per region, by min-conflicts. Each region is pictured as a disc of its
 * target size around its seed; a conflict is two discs overlapping, two regions that may not touch
 * (a forbidden biome pair, or two copies of one biome) with no room for a buffer between their
 * discs, a non-border disc reaching the rim, or a requirement with no disc of an alternative biome
 * (or the rim) within reach. Border biomes seed on the rim and grow along it as a band, so their
 * disc counts as one hex wide.
 */
public final class SeedPlacement {

    // Discs may overlap a little: regions are not round and growth sorts out the contact line.
    private static final double SPACING = 0.8;
    // One hex row of another biome must fit between two regions that may not touch.
    private static final double BUFFER = 1.0;
    // A required contact counts when the discs come within one hex of each other.
    private static final double CONTACT_REACH = 1.0;
    private static final int TABU_STEPS = 10;
    private static final double BORDER_BAND_RADIUS = 1.0;

    private final Partition partition;
    private final HexLattice lattice;
    private final SplittableRandom random;
    private final double[] discRadius;
    private final int[] seedOf;
    private final long[] tabuUntil;

    private SeedPlacement(Partition partition, SplittableRandom random) {
        this.partition = partition;
        this.lattice = partition.lattice();
        this.random = random;
        List<Integer> targets = partition.plan().targetByRegion();
        this.discRadius = new double[targets.size()];
        for (int region = 0; region < targets.size(); region++) {
            double radius = hexagonRadius(targets.get(region));
            discRadius[region] = partition.borderLegal(partition.biomeOf(region)) ? Math.min(BORDER_BAND_RADIUS, radius) : radius;
        }
        this.seedOf = new int[partition.regionCount()];
        this.tabuUntil = new long[lattice.cellCount() * partition.regionCount()];
    }

    /** Places the seeds in the partition, which must be empty; returns the conflicts left. */
    public static int place(Partition partition, SplittableRandom random, long steps) {
        if (partition.unclaimedCount() != partition.lattice().cellCount()) {
            throw new IllegalStateException("seed placement needs an empty partition");
        }
        SeedPlacement placement = new SeedPlacement(partition, random);
        placement.placeRandomly();
        int conflicts = placement.search(steps);
        for (int region = 0; region < partition.regionCount(); region++) {
            partition.assign(placement.seedOf[region], region);
        }
        return conflicts;
    }

    /** Radius of the hexagon of {@code cells} hexes: cells = 3r^2 + 3r + 1. */
    private static double hexagonRadius(int cells) {
        return (Math.sqrt(12.0 * cells - 3) - 3) / 6;
    }

    private void placeRandomly() {
        Arrays.fill(seedOf, Partition.UNCLAIMED);
        for (int region = 0; region < seedOf.length; region++) {
            List<Integer> free = freeCells(region);
            if (free.isEmpty()) {
                throw new IllegalStateException("no free cell deep enough for region " + region + " ("
                    + partition.biome(partition.biomeOf(region)) + ") at radius " + lattice.radius());
            }
            seedOf[region] = free.get(random.nextInt(free.size()));
        }
    }

    private int search(long steps) {
        int conflicts = totalConflicts();
        for (long step = 0; step < steps && conflicts > 0 && !Thread.currentThread().isInterrupted(); step++) {
            moveOneConflictedSeed(step);
            conflicts = totalConflicts();
        }
        return conflicts;
    }

    private void moveOneConflictedSeed(long step) {
        List<Integer> conflicted = new ArrayList<>();
        for (int region = 0; region < seedOf.length; region++) {
            if (conflictsOf(region, seedOf[region]) > 0) {
                conflicted.add(region);
            }
        }
        int region = conflicted.get(random.nextInt(conflicted.size()));
        int from = seedOf[region];
        seedOf[region] = bestCell(region, step);
        tabuUntil[from * seedOf.length + region] = step + TABU_STEPS;
    }

    /** Free, deep-enough, non-tabu cell with the fewest conflicts for the region; ties broken at random. */
    private int bestCell(int region, long step) {
        int best = seedOf[region];
        int bestConflicts = Integer.MAX_VALUE;
        int ties = 0;
        for (int cell : freeCells(region)) {
            if (tabuUntil[cell * seedOf.length + region] > step) {
                continue;
            }
            int conflicts = conflictsOf(region, cell);
            if (conflicts < bestConflicts) {
                best = cell;
                bestConflicts = conflicts;
                ties = 1;
            } else if (conflicts == bestConflicts && random.nextInt(++ties) == 0) {
                best = cell;
            }
        }
        return best;
    }

    private List<Integer> freeCells(int region) {
        int biome = partition.biomeOf(region);
        boolean[] taken = new boolean[lattice.cellCount()];
        for (int other = 0; other < seedOf.length; other++) {
            if (other != region && seedOf[other] != Partition.UNCLAIMED) {
                taken[seedOf[other]] = true;
            }
        }
        List<Integer> free = new ArrayList<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            boolean onRim = lattice.outsideEdgeCount(cell) > 0;
            if (!taken[cell] && partition.deepEnough(cell, biome) && (onRim || !partition.borderLegal(biome))) {
                free.add(cell);
            }
        }
        return free;
    }

    private int totalConflicts() {
        int conflicts = 0;
        for (int region = 0; region < seedOf.length; region++) {
            conflicts += ownConflicts(region, seedOf[region]);
            for (int other = region + 1; other < seedOf.length; other++) {
                conflicts += pairConflict(region, seedOf[region], other, seedOf[other]) ? 1 : 0;
            }
        }
        return conflicts;
    }

    private int conflictsOf(int region, int cell) {
        int conflicts = ownConflicts(region, cell);
        for (int other = 0; other < seedOf.length; other++) {
            conflicts += other != region && pairConflict(region, cell, other, seedOf[other]) ? 1 : 0;
        }
        return conflicts;
    }

    private boolean pairConflict(int region, int cell, int other, int otherCell) {
        int distance = lattice.distance(cell, otherCell);
        double reach = discRadius[region] + discRadius[other];
        return distance < SPACING * reach || (!partition.compatible(region, other) && distance < reach + BUFFER + 1);
    }

    /** Rim and requirement conflicts of one seed. */
    private int ownConflicts(int region, int cell) {
        int biome = partition.biomeOf(region);
        int conflicts = !partition.borderLegal(biome) && lattice.distanceFromOutside(cell) <= discRadius[region] + 1 ? 1 : 0;
        for (Requirement requirement : partition.graph().graph().node(partition.biome(biome)).requirements()) {
            conflicts += requirementMet(region, cell, requirement) ? 0 : 1;
        }
        return conflicts;
    }

    private boolean requirementMet(int region, int cell, Requirement requirement) {
        for (BiomeId alternative : requirement.alternatives()) {
            if (alternative.equals(BiomeGraph.BORDER) ? lattice.distanceFromOutside(cell) <= discRadius[region] + CONTACT_REACH
                : anyWithinReach(region, cell, partition.indexOf(alternative))) {
                return true;
            }
        }
        return false;
    }

    private boolean anyWithinReach(int region, int cell, int biome) {
        for (int other = 0; other < seedOf.length; other++) {
            if (partition.biomeOf(other) == biome
                && lattice.distance(cell, seedOf[other]) <= discRadius[region] + discRadius[other] + CONTACT_REACH) {
                return true;
            }
        }
        return false;
    }
}
