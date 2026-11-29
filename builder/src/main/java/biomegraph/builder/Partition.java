package biomegraph.builder;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexLattice;
import biomegraph.layout.ShapeLimits;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Which biome holds each cell, with the counters every stage reads kept current on each assign or
 * clear: region sizes, internal edges, thin cells, contacts between biomes, rim cells and illegal
 * contacts. Biomes are indexed in graph order.
 */
public final class Partition {

    public static final int UNCLAIMED = -1;
    private static final int THIN_BELOW = ShapeLimits.SAME_REGION_NEIGHBOURS;

    private final HexGraph graph;
    private final HexLattice lattice;
    private final List<BiomeId> biomes;
    private final Map<BiomeId, Integer> indexById = new HashMap<>();
    private final boolean[][] legal;
    private final boolean[] borderLegal;
    private final boolean[][] deepEnough;
    private final int[] biomeAt;
    private final int[] sameNeighbours;
    private final int[] sizes;
    private final int[] internalEdges;
    private final int[] thinCells;
    private final int[] rimCells;
    private final int[][] contacts;
    private int illegalContacts;
    private int unclaimed;

    public Partition(HexGraph graph, HexLattice lattice) {
        this.graph = graph;
        this.lattice = lattice;
        this.biomes = graph.biomes().stream().map(BiomeNode::id).toList();
        for (int biome = 0; biome < biomes.size(); biome++) {
            indexById.put(biomes.get(biome), biome);
        }
        this.legal = legalPairs(graph.graph(), biomes);
        this.borderLegal = new boolean[biomes.size()];
        for (int biome = 0; biome < biomes.size(); biome++) {
            borderLegal[biome] = graph.graph().borderNeighbours().contains(biomes.get(biome));
        }
        this.deepEnough = deepEnough(graph, lattice, biomes);
        this.biomeAt = new int[lattice.cellCount()];
        Arrays.fill(biomeAt, UNCLAIMED);
        this.sameNeighbours = new int[lattice.cellCount()];
        this.sizes = new int[biomes.size()];
        this.internalEdges = new int[biomes.size()];
        this.thinCells = new int[biomes.size()];
        this.rimCells = new int[biomes.size()];
        this.contacts = new int[biomes.size()][biomes.size()];
        this.unclaimed = lattice.cellCount();
    }

    public void assign(int cell, int biome) {
        if (biomeAt[cell] != UNCLAIMED) {
            throw new IllegalStateException("cell " + cell + " already holds " + biomes.get(biomeAt[cell]) + "; clear it before assigning " + biomes.get(biome));
        }
        biomeAt[cell] = biome;
        update(cell, biome, 1);
    }

    public void clear(int cell) {
        int biome = biomeAt[cell];
        if (biome == UNCLAIMED) {
            throw new IllegalStateException("cell " + cell + " is already unclaimed");
        }
        update(cell, biome, -1);
        biomeAt[cell] = UNCLAIMED;
    }

    /** Adds (+1) or removes (-1) the cell's share of every counter; the cell holds the biome meanwhile. */
    private void update(int cell, int biome, int sign) {
        sizes[biome] += sign;
        unclaimed -= sign;
        boolean onRim = lattice.outsideEdgeCount(cell) > 0;
        rimCells[biome] += onRim ? sign : 0;
        illegalContacts += onRim && !borderLegal[biome] ? sign : 0;
        if (sign < 0) {
            thinCells[biome] -= thin(cell);
        }
        for (int neighbour : lattice.neighbours(cell)) {
            updateContact(cell, biome, neighbour, sign);
        }
        if (sign > 0) {
            thinCells[biome] += thin(cell);
        }
    }

    private int thin(int cell) {
        return sameNeighbours[cell] < THIN_BELOW ? 1 : 0;
    }

    private void updateContact(int cell, int biome, int neighbour, int sign) {
        int other = biomeAt[neighbour];
        if (other == UNCLAIMED) {
            return;
        }
        if (other == biome) {
            internalEdges[biome] += sign;
            thinCells[biome] -= thin(neighbour);
            sameNeighbours[neighbour] += sign;
            thinCells[biome] += thin(neighbour);
            sameNeighbours[cell] += sign;
            return;
        }
        contacts[biome][other] += sign;
        contacts[other][biome] += sign;
        illegalContacts += legal[biome][other] ? 0 : sign;
    }

    public int biomeAt(int cell) {
        return biomeAt[cell];
    }

    public int biomeCount() {
        return biomes.size();
    }

    public BiomeId biome(int biome) {
        return biomes.get(biome);
    }

    public int indexOf(BiomeId id) {
        Integer index = indexById.get(id);
        if (index == null) {
            throw new IllegalArgumentException("no biome " + id + " in the partition");
        }
        return index;
    }

    public HexGraph graph() {
        return graph;
    }

    public HexLattice lattice() {
        return lattice;
    }

    public boolean legal(int biome, int other) {
        return legal[biome][other];
    }

    public boolean borderLegal(int biome) {
        return borderLegal[biome];
    }

    /** False when the cell is nearer the edge than the biome's depth, so no legal layout puts it there. */
    public boolean deepEnough(int cell, int biome) {
        return deepEnough[cell][biome];
    }

    public int size(int biome) {
        return sizes[biome];
    }

    public int internalEdges(int biome) {
        return internalEdges[biome];
    }

    /** Claimed cells of the biome with fewer than two same-biome neighbours. */
    public int thinCells(int biome) {
        return thinCells[biome];
    }

    public int rimCells(int biome) {
        return rimCells[biome];
    }

    public int contacts(int biome, int other) {
        return contacts[biome][other];
    }

    /** Neighbouring claimed cells whose biomes may not touch, plus rim cells of non-border biomes. */
    public int illegalContacts() {
        return illegalContacts;
    }

    public int unclaimedCount() {
        return unclaimed;
    }

    public WorldLayout toLayout() {
        if (unclaimed > 0) {
            throw new IllegalStateException(unclaimed + " cells are still unclaimed");
        }
        return new WorldLayout(lattice.radius(), Arrays.stream(biomeAt).mapToObj(biomes::get).toList());
    }

    private static boolean[][] legalPairs(BiomeGraph graph, List<BiomeId> biomes) {
        boolean[][] legal = new boolean[biomes.size()][biomes.size()];
        for (int biome = 0; biome < biomes.size(); biome++) {
            for (int other = 0; other < biomes.size(); other++) {
                legal[biome][other] = biome == other || graph.allowedNeighbours(biomes.get(biome)).contains(biomes.get(other));
            }
        }
        return legal;
    }

    private static boolean[][] deepEnough(HexGraph graph, HexLattice lattice, List<BiomeId> biomes) {
        boolean[][] deepEnough = new boolean[lattice.cellCount()][biomes.size()];
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            for (int biome = 0; biome < biomes.size(); biome++) {
                deepEnough[cell][biome] = graph.depth(biomes.get(biome)).orElse(Integer.MAX_VALUE) <= lattice.distanceFromOutside(cell);
            }
        }
        return deepEnough;
    }
}
