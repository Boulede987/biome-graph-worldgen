package biomegraph.builder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Where a search starts: which region holds each hex and each region's biome, every region connected. */
final class InitialRegions {

    private static final int UNOWNED = -1;

    /** Region of each hex, and biome (graph index) of each region. */
    record Assignment(int[] regionAt, int[] biomeOf) {
    }

    private InitialRegions() {
    }

    /** One random patch per biome, grown a random edge hex at a time until no hex is left. */
    static Assignment open(HexGraph graph, HexLattice lattice, SplittableRandom random) {
        int biomeCount = graph.biomes().size();
        if (biomeCount > lattice.cellCount()) {
            throw new IllegalArgumentException(biomeCount + " biomes do not fit in " + lattice.cellCount() + " hexes (radius " + lattice.radius() + ")");
        }
        int[] owner = new int[lattice.cellCount()];
        Arrays.fill(owner, UNOWNED);
        List<Integer> growing = new ArrayList<>();
        for (int biome = 0; biome < biomeCount; biome++) {
            growing.add(seedPatch(owner, biome, random));
        }
        while (!growing.isEmpty()) {
            growOneHex(lattice, owner, growing, random);
        }
        int[] biomeOf = new int[biomeCount];
        Arrays.setAll(biomeOf, biome -> biome);
        return new Assignment(owner, biomeOf);
    }

    /** The world's connected patches of one biome become the regions; fails on a biome the graph lacks. */
    static Assignment of(HexGraph graph, WorldLayout layout) {
        HexLattice lattice = HexLattice.of(layout.radius());
        if (layout.biomeByCell().size() != lattice.cellCount()) {
            throw new IllegalArgumentException("layout has " + layout.biomeByCell().size() + " hexes, radius " + layout.radius() + " needs " + lattice.cellCount());
        }
        int[] biomeAt = biomeIndexes(graph, layout);
        int[] owner = new int[lattice.cellCount()];
        Arrays.fill(owner, UNOWNED);
        List<Integer> biomeOf = new ArrayList<>();
        for (int hex = 0; hex < owner.length; hex++) {
            claimPatch(lattice, biomeAt, owner, hex, biomeOf);
        }
        return new Assignment(owner, biomeOf.stream().mapToInt(Integer::intValue).toArray());
    }

    private static int seedPatch(int[] owner, int biome, SplittableRandom random) {
        int hex;
        do {
            hex = random.nextInt(owner.length);
        } while (owner[hex] != UNOWNED);
        owner[hex] = biome;
        return hex;
    }

    /** A random growing hex claims a free neighbour; a hex with none stops growing. */
    private static void growOneHex(HexLattice lattice, int[] owner, List<Integer> growing, SplittableRandom random) {
        int index = random.nextInt(growing.size());
        int hex = growing.get(index);
        List<Integer> free = new ArrayList<>();
        for (int neighbour : lattice.neighbours(hex)) {
            if (owner[neighbour] == UNOWNED) {
                free.add(neighbour);
            }
        }
        if (free.isEmpty()) {
            growing.set(index, growing.get(growing.size() - 1));
            growing.remove(growing.size() - 1);
            return;
        }
        int claimed = free.get(random.nextInt(free.size()));
        owner[claimed] = owner[hex];
        growing.add(claimed);
    }

    private static int[] biomeIndexes(HexGraph graph, WorldLayout layout) {
        Map<BiomeId, Integer> index = new HashMap<>();
        for (int biome = 0; biome < graph.biomes().size(); biome++) {
            index.put(graph.biomes().get(biome).id(), biome);
        }
        int[] biomeAt = new int[layout.biomeByCell().size()];
        for (int hex = 0; hex < biomeAt.length; hex++) {
            biomeAt[hex] = biomeIndex(index, layout.biomeByCell().get(hex), hex);
        }
        return biomeAt;
    }

    private static int biomeIndex(Map<BiomeId, Integer> index, BiomeId id, int hex) {
        Integer biome = index.get(id);
        if (biome == null) {
            throw new IllegalArgumentException("the world uses " + id + " at hex " + hex + ", which is not in the graph");
        }
        return biome;
    }

    private static void claimPatch(HexLattice lattice, int[] biomeAt, int[] owner, int hex, List<Integer> biomeOf) {
        if (owner[hex] != UNOWNED) {
            return;
        }
        floodRegion(lattice, biomeAt, owner, hex, biomeOf.size());
        biomeOf.add(biomeAt[hex]);
    }

    private static void floodRegion(HexLattice lattice, int[] biomeAt, int[] owner, int start, int region) {
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        owner[start] = region;
        while (!frontier.isEmpty()) {
            claimSameBiomeNeighbours(lattice, biomeAt, owner, frontier, frontier.removeFirst(), biomeAt[start], region);
        }
    }

    private static void claimSameBiomeNeighbours(HexLattice lattice, int[] biomeAt, int[] owner, Deque<Integer> frontier, int hex, int biome,
                                                 int region) {
        for (int neighbour : lattice.neighbours(hex)) {
            if (owner[neighbour] == UNOWNED && biomeAt[neighbour] == biome) {
                owner[neighbour] = region;
                frontier.add(neighbour);
            }
        }
    }
}
