package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.ShapeLimits;

/** Every Partition counter, either recounted from scratch over the cells or read from the counters. */
record Recount(List<Integer> sizes, List<Integer> internalEdges, List<Integer> thinCells, List<Integer> rimCells,
               List<Integer> biomeContacts, int illegalContacts, int unclaimed, int deadCells) {

    static Recount fromCounters(Partition partition) {
        List<Integer> sizes = new ArrayList<>();
        List<Integer> internalEdges = new ArrayList<>();
        List<Integer> thinCells = new ArrayList<>();
        List<Integer> rimCells = new ArrayList<>();
        List<Integer> biomeContacts = new ArrayList<>();
        for (int region = 0; region < partition.regionCount(); region++) {
            sizes.add(partition.size(region));
            internalEdges.add(partition.internalEdges(region));
            thinCells.add(partition.thinCells(region));
            rimCells.add(partition.rimCells(region));
            for (int biome = 0; biome < partition.biomeCount(); biome++) {
                biomeContacts.add(partition.biomeContacts(region, biome));
            }
        }
        return new Recount(sizes, internalEdges, thinCells, rimCells, biomeContacts, partition.illegalContacts(), partition.unclaimedCount(),
            partition.deadCells());
    }

    static Recount of(Partition partition, HexLattice lattice) {
        Tally tally = new Tally(partition, lattice);
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            tally.countCell(cell);
        }
        return tally.toRecount(deadCells(partition, lattice));
    }

    /** Counters rebuilt cell by cell, without the Partition's incremental bookkeeping. */
    private static final class Tally {

        private final Partition partition;
        private final HexLattice lattice;
        private final BiomeGraph graph;
        private final int[] sizes;
        private final int[] internalEdges;
        private final int[] thinCells;
        private final int[] rimCells;
        private final int[][] biomeContacts;
        private int illegal;
        private int unclaimed;

        Tally(Partition partition, HexLattice lattice) {
            this.partition = partition;
            this.lattice = lattice;
            this.graph = partition.graph().graph();
            int regions = partition.regionCount();
            this.sizes = new int[regions];
            this.internalEdges = new int[regions];
            this.thinCells = new int[regions];
            this.rimCells = new int[regions];
            this.biomeContacts = new int[regions][partition.biomeCount()];
        }

        void countCell(int cell) {
            int region = partition.regionAt(cell);
            if (region == Partition.UNCLAIMED) {
                unclaimed++;
                return;
            }
            sizes[region]++;
            boolean onRim = lattice.outsideEdgeCount(cell) > 0;
            rimCells[region] += onRim ? 1 : 0;
            illegal += onRim && !graph.borderNeighbours().contains(partition.biome(partition.biomeOf(region))) ? 1 : 0;
            int same = 0;
            for (int neighbour : lattice.neighbours(cell)) {
                same += countNeighbour(cell, region, neighbour);
            }
            thinCells[region] += same < ShapeLimits.SAME_REGION_NEIGHBOURS ? 1 : 0;
        }

        /** Counts each pair once, from its lower cell; returns 1 when the neighbour is in the same region. */
        private int countNeighbour(int cell, int region, int neighbour) {
            int other = partition.regionAt(neighbour);
            if (other == Partition.UNCLAIMED) {
                return 0;
            }
            if (other == region) {
                internalEdges[region] += cell < neighbour ? 1 : 0;
                return 1;
            }
            if (cell < neighbour) {
                int biome = partition.biomeOf(region);
                int otherBiome = partition.biomeOf(other);
                biomeContacts[region][otherBiome]++;
                biomeContacts[other][biome]++;
                boolean allowed = biome != otherBiome && graph.allowedNeighbours(partition.biome(biome)).contains(partition.biome(otherBiome));
                illegal += allowed ? 0 : 1;
            }
            return 0;
        }

        Recount toRecount(int deadCells) {
            List<Integer> flatContacts = new ArrayList<>();
            for (int[] row : biomeContacts) {
                flatContacts.addAll(asList(row));
            }
            return new Recount(asList(sizes), asList(internalEdges), asList(thinCells), asList(rimCells), flatContacts, illegal, unclaimed, deadCells);
        }
    }

    /** Unclaimed cells where no biome is deep enough, border-legal on the rim, and allowed beside every claimed neighbour. */
    private static int deadCells(Partition partition, HexLattice lattice) {
        int dead = 0;
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            dead += partition.regionAt(cell) == Partition.UNCLAIMED && !anyFiller(partition, lattice, cell) ? 1 : 0;
        }
        return dead;
    }

    private static boolean anyFiller(Partition partition, HexLattice lattice, int cell) {
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            if (fits(partition, lattice, cell, biome)) {
                return true;
            }
        }
        return false;
    }

    private static boolean fits(Partition partition, HexLattice lattice, int cell, int biome) {
        BiomeGraph graph = partition.graph().graph();
        BiomeId id = partition.biome(biome);
        if (!partition.deepEnough(cell, biome) || (lattice.outsideEdgeCount(cell) > 0 && !graph.borderNeighbours().contains(id))) {
            return false;
        }
        for (int neighbour : lattice.neighbours(cell)) {
            int other = partition.biomeAt(neighbour);
            if (other != Partition.UNCLAIMED && other != biome && !graph.allowedNeighbours(id).contains(partition.biome(other))) {
                return false;
            }
        }
        return true;
    }

    private static List<Integer> asList(int[] values) {
        List<Integer> list = new ArrayList<>();
        for (int value : values) {
            list.add(value);
        }
        return list;
    }
}
