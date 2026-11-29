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
 * Stage 1: one seed cell per biome, by min-conflicts. Each biome is pictured as a disc of its
 * target size around its seed; a conflict is two discs overlapping, two biomes that may not touch
 * with no room for a buffer between their discs, a non-border disc reaching the rim, or a
 * requirement with no alternative disc (or the rim) within reach. Border biomes seed on the rim
 * and grow along it as a band, so their disc counts as one hex wide.
 */
public final class SeedPlacement {

    // Discs may overlap a little: regions are not round and growth sorts out the contact line.
    private static final double SPACING = 0.8;
    // One hex row of another biome must fit between two biomes that may not touch.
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
        int[] targets = SizeTargets.of(partition.graph(), lattice.cellCount());
        this.discRadius = new double[targets.length];
        for (int biome = 0; biome < targets.length; biome++) {
            discRadius[biome] = partition.borderLegal(biome) ? Math.min(BORDER_BAND_RADIUS, hexagonRadius(targets[biome])) : hexagonRadius(targets[biome]);
        }
        this.seedOf = new int[partition.biomeCount()];
        this.tabuUntil = new long[lattice.cellCount() * partition.biomeCount()];
    }

    /** Places the seeds in the partition, which must be empty; returns the conflicts left. */
    public static int place(Partition partition, SplittableRandom random, long steps) {
        if (partition.unclaimedCount() != partition.lattice().cellCount()) {
            throw new IllegalStateException("seed placement needs an empty partition");
        }
        SeedPlacement placement = new SeedPlacement(partition, random);
        placement.placeRandomly();
        int conflicts = placement.search(steps);
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            partition.assign(placement.seedOf[biome], biome);
        }
        return conflicts;
    }

    /** Radius of the hexagon of {@code cells} hexes: cells = 3r^2 + 3r + 1. */
    private static double hexagonRadius(int cells) {
        return (Math.sqrt(12.0 * cells - 3) - 3) / 6;
    }

    private void placeRandomly() {
        Arrays.fill(seedOf, Partition.UNCLAIMED);
        for (int biome = 0; biome < seedOf.length; biome++) {
            List<Integer> free = freeCells(biome);
            if (free.isEmpty()) {
                throw new IllegalStateException("no free cell deep enough for " + partition.biome(biome) + " at radius " + lattice.radius());
            }
            seedOf[biome] = free.get(random.nextInt(free.size()));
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
        for (int biome = 0; biome < seedOf.length; biome++) {
            if (conflictsOf(biome, seedOf[biome]) > 0) {
                conflicted.add(biome);
            }
        }
        int biome = conflicted.get(random.nextInt(conflicted.size()));
        int from = seedOf[biome];
        seedOf[biome] = bestCell(biome, step);
        tabuUntil[from * seedOf.length + biome] = step + TABU_STEPS;
    }

    /** Free, deep-enough, non-tabu cell with the fewest conflicts for the biome; ties broken at random. */
    private int bestCell(int biome, long step) {
        int best = seedOf[biome];
        int bestConflicts = Integer.MAX_VALUE;
        int ties = 0;
        for (int cell : freeCells(biome)) {
            if (tabuUntil[cell * seedOf.length + biome] > step) {
                continue;
            }
            int conflicts = conflictsOf(biome, cell);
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

    private List<Integer> freeCells(int biome) {
        boolean[] taken = new boolean[lattice.cellCount()];
        for (int other = 0; other < seedOf.length; other++) {
            if (other != biome && seedOf[other] != Partition.UNCLAIMED) {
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
        for (int biome = 0; biome < seedOf.length; biome++) {
            conflicts += ownConflicts(biome, seedOf[biome]);
            for (int other = biome + 1; other < seedOf.length; other++) {
                conflicts += pairConflict(biome, seedOf[biome], other, seedOf[other]) ? 1 : 0;
            }
        }
        return conflicts;
    }

    private int conflictsOf(int biome, int cell) {
        int conflicts = ownConflicts(biome, cell);
        for (int other = 0; other < seedOf.length; other++) {
            conflicts += other != biome && pairConflict(biome, cell, other, seedOf[other]) ? 1 : 0;
        }
        return conflicts;
    }

    private boolean pairConflict(int biome, int cell, int other, int otherCell) {
        int distance = lattice.distance(cell, otherCell);
        double reach = discRadius[biome] + discRadius[other];
        return distance < SPACING * reach || (!partition.legal(biome, other) && distance < reach + BUFFER + 1);
    }

    /** Rim and requirement conflicts of one seed. */
    private int ownConflicts(int biome, int cell) {
        int conflicts = !partition.borderLegal(biome) && lattice.distanceFromOutside(cell) <= discRadius[biome] + 1 ? 1 : 0;
        for (Requirement requirement : partition.graph().graph().node(partition.biome(biome)).requirements()) {
            conflicts += requirementMet(biome, cell, requirement) ? 0 : 1;
        }
        return conflicts;
    }

    private boolean requirementMet(int biome, int cell, Requirement requirement) {
        for (BiomeId alternative : requirement.alternatives()) {
            if (alternative.equals(BiomeGraph.BORDER) ? lattice.distanceFromOutside(cell) <= discRadius[biome] + CONTACT_REACH
                : withinReach(biome, cell, partition.indexOf(alternative))) {
                return true;
            }
        }
        return false;
    }

    private boolean withinReach(int biome, int cell, int other) {
        return lattice.distance(cell, seedOf[other]) <= discRadius[biome] + discRadius[other] + CONTACT_REACH;
    }
}
