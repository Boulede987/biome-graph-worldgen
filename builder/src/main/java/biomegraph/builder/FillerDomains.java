package biomegraph.builder;

import java.util.BitSet;

import biomegraph.hex.HexLattice;

/**
 * Per unclaimed cell, the biomes that could still fill it: deep enough, border-legal on the rim,
 * and the same as or legal beside every claimed neighbour. A cell whose set is empty is dead: any
 * region taking it adds an illegal contact. Bitsets as long words, since a graph has more than 64
 * biomes and the sets change on every assign and clear.
 */
final class FillerDomains {

    private static final int WORD_BITS = Long.SIZE;

    private final Partition partition;
    private final HexLattice lattice;
    private final long[][] allowedBeside;
    private final long[][] placeable;
    private final long[][] domains;
    private final boolean[] dead;
    private int deadCells;

    FillerDomains(Partition partition) {
        this.partition = partition;
        this.lattice = partition.lattice();
        int words = (partition.biomeCount() + WORD_BITS - 1) / WORD_BITS;
        this.allowedBeside = new long[partition.biomeCount()][words];
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            fillAllowedBeside(biome);
        }
        this.placeable = new long[lattice.cellCount()][words];
        this.domains = new long[lattice.cellCount()][words];
        this.dead = new boolean[lattice.cellCount()];
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            fillPlaceable(cell);
            recompute(cell);
        }
    }

    private void fillAllowedBeside(int biome) {
        for (int other = 0; other < partition.biomeCount(); other++) {
            if (partition.legal(biome, other)) {
                setBit(allowedBeside[biome], other);
            }
        }
    }

    private void fillPlaceable(int cell) {
        boolean onRim = lattice.outsideEdgeCount(cell) > 0;
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            if (partition.deepEnough(cell, biome) && (!onRim || partition.borderLegal(biome))) {
                setBit(placeable[cell], biome);
            }
        }
    }

    /** Called once the cell's region has changed: its own set and its neighbours' depend on it. */
    void cellChanged(int cell) {
        recompute(cell);
        for (int neighbour : lattice.neighbours(cell)) {
            recompute(neighbour);
        }
    }

    /** The biomes that could fill an unclaimed cell. */
    BitSet domain(int cell) {
        requireUnclaimed(cell);
        return BitSet.valueOf(domains[cell]);
    }

    /** Whether the biome taking this unclaimed cell would leave a live unclaimed neighbour with no filler. */
    boolean emptiedBy(int cell, int biome) {
        requireUnclaimed(cell);
        for (int neighbour : lattice.neighbours(cell)) {
            if (partition.regionAt(neighbour) == Partition.UNCLAIMED && !dead[neighbour] && disjoint(domains[neighbour], allowedBeside[biome])) {
                return true;
            }
        }
        return false;
    }

    /** Unclaimed cells no biome could fill. */
    int deadCells() {
        return deadCells;
    }

    /** A claimed cell keeps a stale set: only unclaimed cells are read. */
    private void recompute(int cell) {
        boolean nowDead = false;
        if (partition.regionAt(cell) == Partition.UNCLAIMED) {
            long[] domain = domains[cell];
            System.arraycopy(placeable[cell], 0, domain, 0, domain.length);
            for (int neighbour : lattice.neighbours(cell)) {
                narrowBy(domain, partition.biomeAt(neighbour));
            }
            nowDead = isEmpty(domain);
        }
        deadCells += (nowDead ? 1 : 0) - (dead[cell] ? 1 : 0);
        dead[cell] = nowDead;
    }

    private void narrowBy(long[] domain, int neighbourBiome) {
        if (neighbourBiome == Partition.UNCLAIMED) {
            return;
        }
        long[] allowed = allowedBeside[neighbourBiome];
        for (int word = 0; word < domain.length; word++) {
            domain[word] &= allowed[word];
        }
    }

    private void requireUnclaimed(int cell) {
        if (partition.regionAt(cell) != Partition.UNCLAIMED) {
            throw new IllegalStateException("cell " + cell + " holds region " + partition.regionAt(cell) + "; filler sets are kept for unclaimed cells only");
        }
    }

    private static void setBit(long[] bits, int index) {
        bits[index / WORD_BITS] |= 1L << (index % WORD_BITS);
    }

    private static boolean isEmpty(long[] bits) {
        for (long word : bits) {
            if (word != 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean disjoint(long[] first, long[] second) {
        for (int word = 0; word < first.length; word++) {
            if ((first[word] & second[word]) != 0) {
                return false;
            }
        }
        return true;
    }
}
