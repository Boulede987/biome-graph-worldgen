package biomegraph.builder;

import java.util.ArrayList;
import java.util.List;

import biomegraph.graph.BiomeGraph;
import biomegraph.hex.HexLattice;
import biomegraph.layout.ShapeLimits;

/** Every Partition counter, either recounted from scratch over the cells or read from the counters. */
record Recount(List<Integer> sizes, List<Integer> internalEdges, List<Integer> thinCells, List<Integer> rimCells,
               List<Integer> contacts, int illegalContacts, int unclaimed) {

    static Recount fromCounters(Partition partition) {
        List<Integer> sizes = new ArrayList<>();
        List<Integer> internalEdges = new ArrayList<>();
        List<Integer> thinCells = new ArrayList<>();
        List<Integer> rimCells = new ArrayList<>();
        List<Integer> contacts = new ArrayList<>();
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            sizes.add(partition.size(biome));
            internalEdges.add(partition.internalEdges(biome));
            thinCells.add(partition.thinCells(biome));
            rimCells.add(partition.rimCells(biome));
            for (int other = 0; other < partition.biomeCount(); other++) {
                contacts.add(partition.contacts(biome, other));
            }
        }
        return new Recount(sizes, internalEdges, thinCells, rimCells, contacts, partition.illegalContacts(), partition.unclaimedCount());
    }

    static Recount of(Partition partition, HexLattice lattice) {
        Tally tally = new Tally(partition, lattice);
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            tally.countCell(cell);
        }
        return tally.toRecount();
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
        private final int[][] contacts;
        private int illegal;
        private int unclaimed;

        Tally(Partition partition, HexLattice lattice) {
            this.partition = partition;
            this.lattice = lattice;
            this.graph = partition.graph().graph();
            int biomes = partition.biomeCount();
            this.sizes = new int[biomes];
            this.internalEdges = new int[biomes];
            this.thinCells = new int[biomes];
            this.rimCells = new int[biomes];
            this.contacts = new int[biomes][biomes];
        }

        void countCell(int cell) {
            int biome = partition.biomeAt(cell);
            if (biome == Partition.UNCLAIMED) {
                unclaimed++;
                return;
            }
            sizes[biome]++;
            boolean onRim = lattice.outsideEdgeCount(cell) > 0;
            rimCells[biome] += onRim ? 1 : 0;
            illegal += onRim && !graph.borderNeighbours().contains(partition.biome(biome)) ? 1 : 0;
            int same = 0;
            for (int neighbour : lattice.neighbours(cell)) {
                same += countNeighbour(cell, biome, neighbour);
            }
            thinCells[biome] += same < ShapeLimits.SAME_REGION_NEIGHBOURS ? 1 : 0;
        }

        /** Counts each pair once, from its lower cell; returns 1 when the neighbour is in the same biome. */
        private int countNeighbour(int cell, int biome, int neighbour) {
            int other = partition.biomeAt(neighbour);
            if (other == Partition.UNCLAIMED) {
                return 0;
            }
            if (other == biome) {
                internalEdges[biome] += cell < neighbour ? 1 : 0;
                return 1;
            }
            if (cell < neighbour) {
                contacts[biome][other]++;
                contacts[other][biome]++;
                illegal += graph.allowedNeighbours(partition.biome(biome)).contains(partition.biome(other)) ? 0 : 1;
            }
            return 0;
        }

        Recount toRecount() {
            List<Integer> flatContacts = new ArrayList<>();
            for (int[] row : contacts) {
                flatContacts.addAll(asList(row));
            }
            return new Recount(asList(sizes), asList(internalEdges), asList(thinCells), asList(rimCells), flatContacts, illegal, unclaimed);
        }
    }

    private static List<Integer> asList(int[] values) {
        List<Integer> list = new ArrayList<>();
        for (int value : values) {
            list.add(value);
        }
        return list;
    }
}
