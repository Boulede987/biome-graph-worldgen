package biomegraph.builder;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.layout.ShapeLimits;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Which region of a {@link RegionPlan} holds each cell, with the counters every stage reads kept
 * current on each assign or clear: per region its size, internal edges, thin cells, rim cells and
 * contacts with each biome, plus the illegal contacts. A contact is illegal between biomes that may
 * not touch and between two copies of one biome, which would merge into one region. Biomes are
 * indexed in graph order.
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
    private final RegionPlan plan;
    private final int[] biomeOfRegion;
    private final int[] regionAt;
    private final int[] sameNeighbours;
    private final int[] sizes;
    private final int[] internalEdges;
    private final int[] thinCells;
    private final int[] rimCells;
    private final int[][] biomeContacts;
    private int illegalContacts;
    private int unclaimed;

    public Partition(HexGraph graph, HexLattice lattice, RegionPlan plan) {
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
        this.plan = plan;
        this.biomeOfRegion = plan.biomeByRegion().stream().mapToInt(Integer::intValue).toArray();
        requireKnownBiomes(biomeOfRegion, biomes.size());
        int regions = biomeOfRegion.length;
        this.regionAt = new int[lattice.cellCount()];
        Arrays.fill(regionAt, UNCLAIMED);
        this.sameNeighbours = new int[lattice.cellCount()];
        this.sizes = new int[regions];
        this.internalEdges = new int[regions];
        this.thinCells = new int[regions];
        this.rimCells = new int[regions];
        this.biomeContacts = new int[regions][biomes.size()];
        this.unclaimed = lattice.cellCount();
    }

    public void assign(int cell, int region) {
        if (regionAt[cell] != UNCLAIMED) {
            throw new IllegalStateException("cell " + cell + " already holds region " + regionAt[cell] + " (" + biomes.get(biomeOfRegion[regionAt[cell]])
                + "); clear it before assigning region " + region + " (" + biomes.get(biomeOfRegion[region]) + ")");
        }
        regionAt[cell] = region;
        update(cell, region, 1);
    }

    public void clear(int cell) {
        int region = regionAt[cell];
        if (region == UNCLAIMED) {
            throw new IllegalStateException("cell " + cell + " is already unclaimed");
        }
        update(cell, region, -1);
        regionAt[cell] = UNCLAIMED;
    }

    /** Adds (+1) or removes (-1) the cell's share of every counter; the cell holds the region meanwhile. */
    private void update(int cell, int region, int sign) {
        sizes[region] += sign;
        unclaimed -= sign;
        boolean onRim = lattice.outsideEdgeCount(cell) > 0;
        rimCells[region] += onRim ? sign : 0;
        illegalContacts += onRim && !borderLegal[biomeOfRegion[region]] ? sign : 0;
        if (sign < 0) {
            thinCells[region] -= thin(cell);
        }
        for (int neighbour : lattice.neighbours(cell)) {
            updateContact(cell, region, neighbour, sign);
        }
        if (sign > 0) {
            thinCells[region] += thin(cell);
        }
    }

    private int thin(int cell) {
        return sameNeighbours[cell] < THIN_BELOW ? 1 : 0;
    }

    private void updateContact(int cell, int region, int neighbour, int sign) {
        int otherRegion = regionAt[neighbour];
        if (otherRegion == UNCLAIMED) {
            return;
        }
        if (otherRegion == region) {
            internalEdges[region] += sign;
            thinCells[region] -= thin(neighbour);
            sameNeighbours[neighbour] += sign;
            thinCells[region] += thin(neighbour);
            sameNeighbours[cell] += sign;
            return;
        }
        biomeContacts[region][biomeOfRegion[otherRegion]] += sign;
        biomeContacts[otherRegion][biomeOfRegion[region]] += sign;
        illegalContacts += compatible(region, otherRegion) ? 0 : sign;
    }

    public int regionAt(int cell) {
        return regionAt[cell];
    }

    /** Biome of the region holding the cell, or {@link #UNCLAIMED}. */
    public int biomeAt(int cell) {
        int region = regionAt[cell];
        return region == UNCLAIMED ? UNCLAIMED : biomeOfRegion[region];
    }

    public RegionPlan plan() {
        return plan;
    }

    public int regionCount() {
        return biomeOfRegion.length;
    }

    public int biomeOf(int region) {
        return biomeOfRegion[region];
    }

    /** Size limits of the region's biome. */
    public HexCountRange hexCount(int region) {
        return graph.hexCount(biomes.get(biomeOfRegion[region]));
    }

    /** Whether two regions may share an edge: the same region, or different biomes that may touch. */
    public boolean compatible(int region, int otherRegion) {
        if (region == otherRegion) {
            return true;
        }
        int biome = biomeOfRegion[region];
        int other = biomeOfRegion[otherRegion];
        return biome != other && legal[biome][other];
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

    public int size(int region) {
        return sizes[region];
    }

    public int internalEdges(int region) {
        return internalEdges[region];
    }

    /** Claimed cells of the region with fewer than two neighbours in the same region. */
    public int thinCells(int region) {
        return thinCells[region];
    }

    public int rimCells(int region) {
        return rimCells[region];
    }

    /** Edges between the region and cells of the biome held by other regions. */
    public int biomeContacts(int region, int biome) {
        return biomeContacts[region][biome];
    }

    /** Neighbouring claimed cells of regions that may not touch, plus rim cells of non-border biomes. */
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
        return new WorldLayout(lattice.radius(), Arrays.stream(regionAt).mapToObj(region -> biomes.get(biomeOfRegion[region])).toList());
    }

    private static void requireKnownBiomes(int[] biomeOfRegion, int biomeCount) {
        for (int region = 0; region < biomeOfRegion.length; region++) {
            if (biomeOfRegion[region] < 0 || biomeOfRegion[region] >= biomeCount) {
                throw new IllegalArgumentException("region " + region + " holds biome index " + biomeOfRegion[region] + ", the graph has " + biomeCount + " biomes");
            }
        }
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
