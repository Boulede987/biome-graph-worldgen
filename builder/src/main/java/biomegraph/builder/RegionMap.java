package biomegraph.builder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.layout.ShapeLimits;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * A map where every hex belongs to a region and every region has a biome. Per region it keeps the
 * size, internal edges, thin hexes, rim hexes and edges shared with every other region. Invariant:
 * after every change, the kept cost equals a full recount. Regions can empty out; an empty
 * region's slot is reused. Biomes are indexed in graph order.
 */
public final class RegionMap {

    private static final int THIN_WHEN_SAME_NEIGHBOURS_BELOW = ShapeLimits.SAME_REGION_NEIGHBOURS;
    private static final int INITIAL_SLOTS = 16;
    private static final int SLOT_GROWTH_FACTOR = 2;
    /** A moving hex touches its old and new regions, then its neighbours' regions. */
    private static final int MOVE_ENDPOINTS = 2;
    private static final int NO_REGION = -1;

    private final HexGraph graph;
    private final HexLattice lattice;
    private final List<BiomeId> biomes;
    private final RuleCost rules;
    private final int[][] neighbours;
    private final boolean[] onRim;
    private final int[] regionAt;
    private final int[] sameNeighbours;
    private final int[] liveRegionsOfBiome;
    private int missingBiomes;
    private int slots;
    private int[] biomeOf;
    private int[] sizes;
    private int[] thinHexes;
    private int[] rimHexes;
    /** Hex edges between two regions; on the diagonal, edges inside the region. */
    private int[][] edges;
    /** Hex edges between a region and other regions of each biome. */
    private int[][] biomeContacts;
    private long cost;

    /** A state to come back to: which region holds each hex, and each region's biome. */
    record Snapshot(int[] regionAt, int[] biomeOf) {
    }

    private RegionMap(HexGraph graph, HexLattice lattice, int[] regionAt, int[] biomeOf) {
        this.graph = graph;
        this.lattice = lattice;
        this.biomes = graph.biomes().stream().map(BiomeNode::id).toList();
        this.rules = new RuleCost(graph, biomes, lattice.cellCount());
        this.neighbours = new int[lattice.cellCount()][];
        this.onRim = new boolean[lattice.cellCount()];
        for (int hex = 0; hex < lattice.cellCount(); hex++) {
            neighbours[hex] = lattice.neighbours(hex);
            onRim[hex] = lattice.outsideEdgeCount(hex) > 0;
        }
        this.regionAt = new int[lattice.cellCount()];
        this.sameNeighbours = new int[lattice.cellCount()];
        this.liveRegionsOfBiome = new int[biomes.size()];
        load(regionAt, biomeOf);
    }

    /** One random patch per biome, grown a random edge hex at a time until no hex is left. */
    public static RegionMap open(HexGraph graph, HexLattice lattice, SplittableRandom random) {
        InitialRegions.Assignment start = InitialRegions.open(graph, lattice, random);
        return new RegionMap(graph, lattice, start.regionAt(), start.biomeOf());
    }

    /** The world's connected patches of one biome become the regions; fails on a biome the graph lacks. */
    public static RegionMap of(HexGraph graph, WorldLayout layout) {
        InitialRegions.Assignment start = InitialRegions.of(graph, layout);
        return new RegionMap(graph, HexLattice.of(layout.radius()), start.regionAt(), start.biomeOf());
    }

    /** Moves one hex into another region, which may be empty; updates every counter and the cost. */
    public void transfer(int hex, int to) {
        requireRegion(to);
        int from = regionAt[hex];
        if (from == to) {
            throw new IllegalArgumentException("hex " + hex + " is already in region " + to);
        }
        int[] touched = touchedRegions(hex, from, to);
        long before = localCost(touched) + unionsAround(from, to);
        long linkChange = moveHex(hex, from, to);
        cost += linkChange + localCost(touched) + unionsAround(from, to) - before;
    }

    /** Gives a region another biome; its contacts, rim and requirements are repriced. */
    public void setBiome(int region, int biome) {
        requireRegion(region);
        requireBiome(biome);
        int old = biomeOf[region];
        if (old == biome) {
            return;
        }
        int[] touched = regionAndNeighbours(region);
        long before = regionAndContactsCost(touched, region);
        for (int other = 0; other < slots; other++) {
            moveContacts(other, region, old, biome);
        }
        if (sizes[region] > 0) {
            changeLive(old, -1);
            changeLive(biome, 1);
        }
        biomeOf[region] = biome;
        cost += regionAndContactsCost(touched, region) - before;
    }

    /** An empty region of the biome, in a free slot; it costs nothing until it gets a hex. */
    public int addRegion(int biome) {
        requireBiome(biome);
        for (int region = 0; region < slots; region++) {
            if (sizes[region] == 0) {
                biomeOf[region] = biome;
                return region;
            }
        }
        ensureCapacity(slots + 1);
        slots++;
        biomeOf[slots - 1] = biome;
        return slots - 1;
    }

    public long cost() {
        return cost;
    }

    Snapshot snapshot() {
        return new Snapshot(regionAt.clone(), Arrays.copyOf(biomeOf, slots));
    }

    void restore(Snapshot snapshot) {
        if (snapshot.regionAt().length != regionAt.length) {
            throw new IllegalArgumentException("snapshot holds " + snapshot.regionAt().length + " hexes, the map has " + regionAt.length);
        }
        load(snapshot.regionAt(), snapshot.biomeOf());
    }

    /** A fresh map from the same state, every counter and the cost recounted from scratch. */
    RegionMap recounted() {
        return new RegionMap(graph, lattice, regionAt.clone(), Arrays.copyOf(biomeOf, slots));
    }

    public WorldLayout toLayout() {
        return new WorldLayout(lattice.radius(), Arrays.stream(regionAt).mapToObj(region -> biomes.get(biomeOf[region])).toList());
    }

    /** Non-empty regions per biome, in graph order. */
    public List<Integer> regionsPerBiome() {
        return Arrays.stream(liveRegionsOfBiome).boxed().toList();
    }

    public int regionAt(int hex) {
        return regionAt[hex];
    }

    public int biomeOf(int region) {
        return biomeOf[region];
    }

    public int size(int region) {
        return sizes[region];
    }

    int internalEdges(int region) {
        return edges[region][region];
    }

    int thinHexes(int region) {
        return thinHexes[region];
    }

    int rimHexes(int region) {
        return rimHexes[region];
    }

    int biomeContacts(int region, int biome) {
        return biomeContacts[region][biome];
    }

    /** Hex edges shared by two different regions. */
    int sharedEdges(int region, int other) {
        return edges[region][other];
    }

    /** Whether regions of two different biomes may touch. */
    boolean allowed(int biome, int other) {
        return rules.allowed(biome, other);
    }

    /** Hexes one region of the biome may cover. */
    HexCountRange sizeRange(int biome) {
        return rules.sizeRange(biome);
    }

    int liveRegions(int biome) {
        return liveRegionsOfBiome[biome];
    }

    /** Region slots, empty ones included. */
    int slots() {
        return slots;
    }

    int hexCount() {
        return regionAt.length;
    }

    int biomeCount() {
        return biomes.size();
    }

    int[] neighbours(int hex) {
        return neighbours[hex];
    }

    HexLattice lattice() {
        return lattice;
    }

    /** Non-empty regions sharing at least one hex edge with this one, in slot order. */
    List<Integer> neighbouringRegions(int region) {
        List<Integer> neighbours = new ArrayList<>();
        for (int other = 0; other < slots; other++) {
            if (other != region && edges[region][other] > 0) {
                neighbours.add(other);
            }
        }
        return neighbours;
    }

    /** Hexes of the region, in hex order. */
    List<Integer> hexesOf(int region) {
        List<Integer> hexes = new ArrayList<>(sizes[region]);
        for (int hex = 0; hex < regionAt.length; hex++) {
            if (regionAt[hex] == region) {
                hexes.add(hex);
            }
        }
        return hexes;
    }

    /** A random non-empty region. */
    int randomRegion(SplittableRandom random) {
        if (missingBiomes == biomes.size()) {
            throw new IllegalStateException("no region holds a hex");
        }
        int region;
        do {
            region = random.nextInt(slots);
        } while (sizes[region] == 0);
        return region;
    }

    /** Updates the counters for one hex changing region; returns the change in contact and rim cost. */
    private long moveHex(int hex, int from, int to) {
        int fromBiome = biomeOf[from];
        int toBiome = biomeOf[to];
        if (sizes[to] == 0) {
            changeLive(toBiome, 1);
        }
        thinHexes[from] -= thin(hex);
        long linkChange = 0;
        for (int neighbour : neighbours[hex]) {
            linkChange += crossEdge(neighbour, from, fromBiome, to, toBiome);
        }
        regionAt[hex] = to;
        sameNeighbours[hex] = neighboursIn(hex, to);
        thinHexes[to] += thin(hex);
        sizes[from]--;
        sizes[to]++;
        if (onRim[hex]) {
            rimHexes[from]--;
            rimHexes[to]++;
            linkChange += rules.rimCost(toBiome) - rules.rimCost(fromBiome);
        }
        if (sizes[from] == 0) {
            changeLive(fromBiome, -1);
        }
        return linkChange;
    }

    /** The edge to one neighbour moves from region 'from' to region 'to'; returns the change in contact cost. */
    private long crossEdge(int neighbour, int from, int fromBiome, int to, int toBiome) {
        int other = regionAt[neighbour];
        return joinNeighbour(neighbour, other, to, toBiome) - leaveNeighbour(neighbour, other, from, fromBiome);
    }

    private int neighboursIn(int hex, int region) {
        int count = 0;
        for (int neighbour : neighbours[hex]) {
            count += regionAt[neighbour] == region ? 1 : 0;
        }
        return count;
    }

    /** Region 'region' changes biome; region 'other' sees its shared edges move between the two biomes' contact counts. */
    private void moveContacts(int other, int region, int oldBiome, int newBiome) {
        int shared = other == region ? 0 : edges[region][other];
        biomeContacts[other][oldBiome] -= shared;
        biomeContacts[other][newBiome] += shared;
    }

    private void requireRegion(int region) {
        if (region < 0 || region >= slots) {
            throw new IllegalArgumentException("region " + region + " does not exist, " + slots + " slots");
        }
    }

    private void requireBiome(int biome) {
        if (biome < 0 || biome >= biomes.size()) {
            throw new IllegalArgumentException("biome " + biome + " does not exist, " + biomes.size() + " biomes");
        }
    }

    /** The hex leaves region 'from'; returns the contact cost that edge carried. */
    private long leaveNeighbour(int neighbour, int other, int from, int fromBiome) {
        if (other == from) {
            edges[from][from]--;
            thinHexes[from] -= thin(neighbour);
            sameNeighbours[neighbour]--;
            thinHexes[from] += thin(neighbour);
            return 0;
        }
        edges[from][other]--;
        edges[other][from]--;
        biomeContacts[from][biomeOf[other]]--;
        biomeContacts[other][fromBiome]--;
        return rules.pairCost(fromBiome, biomeOf[other]);
    }

    /** The hex joins region 'to'; returns the contact cost the edge now carries. */
    private long joinNeighbour(int neighbour, int other, int to, int toBiome) {
        if (other == to) {
            edges[to][to]++;
            thinHexes[to] -= thin(neighbour);
            sameNeighbours[neighbour]++;
            thinHexes[to] += thin(neighbour);
            return 0;
        }
        edges[to][other]++;
        edges[other][to]++;
        biomeContacts[to][biomeOf[other]]++;
        biomeContacts[other][toBiome]++;
        return rules.pairCost(toBiome, biomeOf[other]);
    }

    private int thin(int hex) {
        return sameNeighbours[hex] < THIN_WHEN_SAME_NEIGHBOURS_BELOW ? 1 : 0;
    }

    /** Own cost and requirements of the regions, plus the presence cost. */
    private long localCost(int[] regions) {
        long local = presenceCost();
        for (int region : regions) {
            local += ownCost(region) + rules.requirementCost(this, region);
        }
        return local;
    }

    /** What a biome change reprices: the region's neighbourhood, its contacts, its rim and its same-biome unions. */
    private long regionAndContactsCost(int[] touched, int region) {
        return localCost(touched) + linkCost(region) + (long) rimHexes[region] * rules.rimCost(biomeOf[region]) + unionsWith(region, NO_REGION);
    }

    /**
     * A hex moving between two regions changes only their sizes, edges and thin hexes, so only unions
     * with one of the two can change price; the pair of the two themselves is counted once.
     */
    private long unionsAround(int from, int to) {
        return unionsWith(from, NO_REGION) + unionsWith(to, from);
    }

    /** Union price of the region with every same-biome region it touches, except the skipped one. */
    private long unionsWith(int region, int skipped) {
        if (biomeContacts[region][biomeOf[region]] == 0) {
            return 0;
        }
        long unions = 0;
        for (int other = 0; other < slots; other++) {
            unions += other == skipped ? 0 : unionPrice(region, other);
        }
        return unions;
    }

    /** Two touching regions of one biome form one region, priced by the rules of their union. */
    private long unionPrice(int region, int other) {
        if (other == region || edges[region][other] == 0 || biomeOf[other] != biomeOf[region]) {
            return 0;
        }
        return rules.unionCost(biomeOf[region], partOf(region), partOf(other), edges[region][other]);
    }

    private RuleCost.Part partOf(int region) {
        return new RuleCost.Part(sizes[region], edges[region][region], thinHexes[region]);
    }

    private long ownCost(int region) {
        return rules.regionCost(biomeOf[region], sizes[region], edges[region][region], thinHexes[region]);
    }

    private long presenceCost() {
        return rules.presenceCost(missingBiomes);
    }

    private void changeLive(int biome, int change) {
        missingBiomes += liveRegionsOfBiome[biome] == 0 ? -1 : 0;
        liveRegionsOfBiome[biome] += change;
        missingBiomes += liveRegionsOfBiome[biome] == 0 ? 1 : 0;
    }

    private long linkCost(int region) {
        long links = 0;
        for (int other = 0; other < slots; other++) {
            if (other != region && edges[region][other] > 0) {
                links += (long) edges[region][other] * rules.pairCost(biomeOf[region], biomeOf[other]);
            }
        }
        return links;
    }

    /** The two regions a hex moves between and the regions around it, each once. */
    private int[] touchedRegions(int hex, int from, int to) {
        int[] touched = new int[neighbours[hex].length + MOVE_ENDPOINTS];
        int count = 0;
        touched[count++] = from;
        touched[count++] = to;
        for (int neighbour : neighbours[hex]) {
            count = addOnce(touched, count, regionAt[neighbour]);
        }
        return Arrays.copyOf(touched, count);
    }

    private int[] regionAndNeighbours(int region) {
        int[] touched = new int[slots];
        int count = 0;
        touched[count++] = region;
        for (int other = 0; other < slots; other++) {
            if (other != region && edges[region][other] > 0) {
                touched[count++] = other;
            }
        }
        return Arrays.copyOf(touched, count);
    }

    private static int addOnce(int[] regions, int count, int region) {
        for (int index = 0; index < count; index++) {
            if (regions[index] == region) {
                return count;
            }
        }
        regions[count] = region;
        return count + 1;
    }

    /** Sets the state and recounts every counter and the cost from it. */
    private void load(int[] owner, int[] biomesOfRegions) {
        System.arraycopy(owner, 0, regionAt, 0, owner.length);
        ensureCapacity(Math.max(INITIAL_SLOTS, biomesOfRegions.length));
        slots = biomesOfRegions.length;
        System.arraycopy(biomesOfRegions, 0, biomeOf, 0, slots);
        Arrays.fill(sizes, 0);
        Arrays.fill(thinHexes, 0);
        Arrays.fill(rimHexes, 0);
        Arrays.fill(liveRegionsOfBiome, 0);
        for (int[] row : edges) {
            Arrays.fill(row, 0);
        }
        for (int[] row : biomeContacts) {
            Arrays.fill(row, 0);
        }
        for (int hex = 0; hex < regionAt.length; hex++) {
            countHex(hex);
        }
        for (int region = 0; region < slots; region++) {
            liveRegionsOfBiome[biomeOf[region]] += sizes[region] > 0 ? 1 : 0;
        }
        missingBiomes = (int) Arrays.stream(liveRegionsOfBiome).filter(live -> live == 0).count();
        cost = totalCost();
    }

    private void countHex(int hex) {
        int region = regionAt[hex];
        if (region < 0 || region >= slots) {
            throw new IllegalArgumentException("hex " + hex + " holds region " + region + ", only " + slots + " regions exist");
        }
        sizes[region]++;
        rimHexes[region] += onRim[hex] ? 1 : 0;
        int same = 0;
        for (int neighbour : neighbours[hex]) {
            int other = regionAt[neighbour];
            same += other == region ? 1 : 0;
            if (hex < neighbour) {
                countEdge(region, other);
            }
        }
        sameNeighbours[hex] = same;
        thinHexes[region] += thin(hex);
    }

    private void countEdge(int region, int other) {
        if (region == other) {
            edges[region][region]++;
            return;
        }
        edges[region][other]++;
        edges[other][region]++;
        biomeContacts[region][biomeOf[other]]++;
        biomeContacts[other][biomeOf[region]]++;
    }

    private long totalCost() {
        long total = presenceCost();
        for (int region = 0; region < slots; region++) {
            total += regionTotal(region) + contactsWithLowerRegions(region);
        }
        return total;
    }

    private long regionTotal(int region) {
        return ownCost(region) + rules.requirementCost(this, region) + (long) rimHexes[region] * rules.rimCost(biomeOf[region]);
    }

    private long contactsWithLowerRegions(int region) {
        long contacts = 0;
        for (int other = 0; other < region; other++) {
            long contact = (long) edges[region][other] * rules.pairCost(biomeOf[region], biomeOf[other]);
            contacts += contact + unionPrice(region, other);
        }
        return contacts;
    }

    /** Grows the per-region arrays to hold at least this many slots; new slots start empty. */
    private void ensureCapacity(int wanted) {
        int capacity = biomeOf == null ? 0 : biomeOf.length;
        if (wanted <= capacity) {
            return;
        }
        int newCapacity = Math.max(wanted, capacity * SLOT_GROWTH_FACTOR);
        biomeOf = biomeOf == null ? new int[newCapacity] : Arrays.copyOf(biomeOf, newCapacity);
        sizes = sizes == null ? new int[newCapacity] : Arrays.copyOf(sizes, newCapacity);
        thinHexes = thinHexes == null ? new int[newCapacity] : Arrays.copyOf(thinHexes, newCapacity);
        rimHexes = rimHexes == null ? new int[newCapacity] : Arrays.copyOf(rimHexes, newCapacity);
        int[][] grownEdges = new int[newCapacity][newCapacity];
        int[][] grownContacts = new int[newCapacity][biomes.size()];
        for (int region = 0; region < capacity; region++) {
            copyRegionRows(region, capacity, grownEdges, grownContacts);
        }
        edges = grownEdges;
        biomeContacts = grownContacts;
    }

    private void copyRegionRows(int region, int capacity, int[][] grownEdges, int[][] grownContacts) {
        System.arraycopy(edges[region], 0, grownEdges[region], 0, capacity);
        System.arraycopy(biomeContacts[region], 0, grownContacts[region], 0, biomes.size());
    }
}
