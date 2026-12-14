package biomegraph.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.TreeSet;

import biomegraph.graph.AllowedPair;
import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.CompactShape;
import biomegraph.graph.WidthRange;
import biomegraph.hex.HexLattice;
import biomegraph.hex.HexUnits;
import biomegraph.hex.Perimeter;

/**
 * Graphs derived from a world with one region per biome, so that world satisfies them: a graph
 * known to have a valid world. Exact allows only what the world shows; loose adds random pairs,
 * border biomes and slack on sizes and shapes, closer to a hand-written graph.
 */
public final class WitnessGraphs {

    private static final double LOOSE_EXTRA_SHARE = 0.25;
    private static final double LOOSE_WIDTH_SLACK = 1.3;
    private static final double LOOSE_RATIO_SLACK = 0.5;
    private static final double RATIO_STEP = 100.0;
    /** A region with a hex short of two same-region neighbours needs a minimum under 3 hexes, so the neighbour rule is off. */
    private static final int NO_NEIGHBOUR_RULE_MIN_BLOCKS = HexUnits.HEX_WIDTH_BLOCKS;

    private WitnessGraphs() {
    }

    public static BiomeGraph exact(WorldLayout layout) {
        RegionCensus census = RegionCensus.of(layout);
        List<BiomeNode> nodes = new ArrayList<>();
        census.regions().forEach((biome, region) -> nodes.add(exactNode(biome, region)));
        return new BiomeGraph(nodes, pairs(census.contacts()), new TreeSet<>(census.rimBiomes()));
    }

    public static BiomeGraph loose(WorldLayout layout, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        RegionCensus census = RegionCensus.of(layout);
        List<BiomeNode> nodes = new ArrayList<>();
        census.regions().forEach((biome, region) -> nodes.add(looseNode(exactNode(biome, region))));
        List<BiomeId> biomes = new ArrayList<>(census.regions().keySet());
        TreeSet<List<BiomeId>> contacts = new TreeSet<>(WitnessGraphs::compareContacts);
        contacts.addAll(census.contacts());
        TreeSet<BiomeId> border = new TreeSet<>(census.rimBiomes());
        for (int first = 0; first < biomes.size(); first++) {
            if (random.nextDouble() < LOOSE_EXTRA_SHARE) {
                border.add(biomes.get(first));
            }
            for (int second = first + 1; second < biomes.size(); second++) {
                if (random.nextDouble() < LOOSE_EXTRA_SHARE) {
                    contacts.add(List.of(biomes.get(first), biomes.get(second)));
                }
            }
        }
        return new BiomeGraph(nodes, pairs(contacts), border);
    }

    /** Widths whose hex range covers the region's size; shape ratio just large enough for its outline. */
    private static BiomeNode exactNode(BiomeId biome, RegionCensus.Region region) {
        double width = HexUnits.HEX_WIDTH_BLOCKS * Math.sqrt(region.size());
        int minBlocks = region.thinCells() > 0 ? NO_NEIGHBOUR_RULE_MIN_BLOCKS : (int) Math.floor(width);
        int maxBlocks = (int) Math.ceil(width);
        double ratio = Math.max(1.0, Math.ceil(RATIO_STEP * region.perimeter() / Perimeter.minimum(region.size())) / RATIO_STEP);
        return new BiomeNode(biome, new WidthRange(minBlocks, maxBlocks), OptionalInt.empty(), new CompactShape(ratio), List.of());
    }

    private static BiomeNode looseNode(BiomeNode exact) {
        int minBlocks = Math.max(NO_NEIGHBOUR_RULE_MIN_BLOCKS, (int) Math.floor(exact.width().minBlocks() / LOOSE_WIDTH_SLACK));
        int maxBlocks = (int) Math.ceil(exact.width().maxBlocks() * LOOSE_WIDTH_SLACK);
        double ratio = ((CompactShape) exact.shape()).maxPerimeterRatio() + LOOSE_RATIO_SLACK;
        return new BiomeNode(exact.id(), new WidthRange(minBlocks, maxBlocks), OptionalInt.empty(),
            new CompactShape(ratio), List.of());
    }

    private static List<AllowedPair> pairs(Iterable<List<BiomeId>> contacts) {
        List<AllowedPair> pairs = new ArrayList<>();
        contacts.forEach(contact -> pairs.add(new AllowedPair(contact.get(0), contact.get(1), OptionalInt.empty())));
        return pairs;
    }

    private static int compareContacts(List<BiomeId> first, List<BiomeId> second) {
        int byFirst = first.get(0).compareTo(second.get(0));
        return byFirst != 0 ? byFirst : first.get(1).compareTo(second.get(1));
    }

    /** Per biome its one region's size, outline and thin hexes; the biome pairs that touch; the biomes on the rim. */
    private record RegionCensus(Map<BiomeId, Region> regions, TreeSet<List<BiomeId>> contacts, TreeSet<BiomeId> rimBiomes) {

        private record Region(int size, int perimeter, int thinCells) {
        }

        private static final class Tally {
            private int cells;
            private int outline;
            private int thinCells;
        }

        static RegionCensus of(WorldLayout layout) {
            HexLattice lattice = HexLattice.of(layout.radius());
            Map<BiomeId, Tally> tallies = new TreeMap<>();
            TreeSet<List<BiomeId>> contacts = new TreeSet<>(WitnessGraphs::compareContacts);
            TreeSet<BiomeId> rim = new TreeSet<>();
            for (int cell = 0; cell < lattice.cellCount(); cell++) {
                countCell(lattice, layout, cell, tallies, contacts, rim);
            }
            Map<BiomeId, Region> regions = new TreeMap<>();
            tallies.forEach((biome, tally) -> regions.put(biome, new Region(tally.cells, tally.outline, tally.thinCells)));
            return new RegionCensus(regions, contacts, rim);
        }

        private static void countCell(HexLattice lattice, WorldLayout layout, int cell, Map<BiomeId, Tally> tallies,
                                      TreeSet<List<BiomeId>> contacts, TreeSet<BiomeId> rim) {
            BiomeId here = layout.biomeByCell().get(cell);
            Tally tally = tallies.computeIfAbsent(here, biome -> new Tally());
            int same = 0;
            for (int neighbour : lattice.neighbours(cell)) {
                BiomeId there = layout.biomeByCell().get(neighbour);
                if (there.equals(here)) {
                    same++;
                } else if (here.compareTo(there) < 0) {
                    contacts.add(List.of(here, there));
                }
            }
            tally.cells++;
            tally.outline += ShapeLimits.perimeter(1, 0) - same;
            tally.thinCells += same < ShapeLimits.SAME_REGION_NEIGHBOURS ? 1 : 0;
            if (lattice.outsideEdgeCount(cell) > 0) {
                rim.add(here);
            }
        }
    }
}
