package biomegraph.layout;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/**
 * Checks a finished layout against every rule, written apart from the builder so a builder bug
 * cannot hide its own mistakes. A region is a connected patch of one biome; every biome needs at
 * least one, and each region is checked on its own.
 */
public final class LayoutValidator {

    private LayoutValidator() {
    }

    public static List<LayoutViolation> violations(HexGraph graph, WorldLayout layout) {
        HexLattice lattice = HexLattice.of(layout.radius());
        requireSize(lattice, layout);
        List<LayoutViolation> deleted = deletedBiomes(graph, layout);
        if (!deleted.isEmpty()) {
            return deleted;
        }
        List<LayoutViolation> violations = new ArrayList<>();
        for (BiomeNode biome : graph.biomes()) {
            checkBiome(graph, lattice, layout, biome, violations);
        }
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            checkContacts(graph.graph(), lattice, layout, cell, violations);
        }
        return violations;
    }

    private static void requireSize(HexLattice lattice, WorldLayout layout) {
        if (layout.biomeByCell().size() != lattice.cellCount()) {
            throw new IllegalArgumentException("layout has " + layout.biomeByCell().size() + " cells, radius " + layout.radius() + " needs " + lattice.cellCount());
        }
    }

    /** One violation per biome the layout uses but the graph lacks, in id order. */
    private static List<LayoutViolation> deletedBiomes(HexGraph graph, WorldLayout layout) {
        SortedMap<BiomeId, Integer> hexesOfDeleted = new TreeMap<>();
        for (BiomeId biome : layout.biomeByCell()) {
            if (!graph.contains(biome)) {
                hexesOfDeleted.merge(biome, 1, Integer::sum);
            }
        }
        List<LayoutViolation> violations = new ArrayList<>();
        hexesOfDeleted.forEach((biome, hexes) -> violations.add(new LayoutViolation(RuleKind.DELETED_BIOME, biome, "is not in the graph (" + hexes + " hexes)")));
        return violations;
    }

    private static void checkBiome(HexGraph graph, HexLattice lattice, WorldLayout layout, BiomeNode biome, List<LayoutViolation> violations) {
        List<List<Integer>> regions = regionsOf(lattice, layout, biome.id());
        if (regions.isEmpty()) {
            violations.add(new LayoutViolation(RuleKind.PRESENCE, biome.id(), "has no region"));
        }
        regions.forEach(region -> checkRegion(graph, lattice, layout, biome, region, violations));
    }

    private static void checkRegion(HexGraph graph, HexLattice lattice, WorldLayout layout, BiomeNode biome, List<Integer> region, List<LayoutViolation> violations) {
        HexCountRange range = graph.hexCount(biome.id());
        if (region.size() < range.min() || region.size() > range.max()) {
            violations.add(new LayoutViolation(RuleKind.SIZE, biome.id(), regionName(region) + " covers " + region.size() + " hexes, allowed " + range.min() + ".." + range.max()));
        }
        checkShape(graph, lattice, layout, biome, region, violations);
        biome.requirements().forEach(requirement -> checkRequirement(lattice, layout, biome.id(), region, requirement, violations));
    }

    private static void checkShape(HexGraph graph, HexLattice lattice, WorldLayout layout, BiomeNode biome, List<Integer> region, List<LayoutViolation> violations) {
        int sameNeighbourSides = 0;
        int thinCells = 0;
        for (int cell : region) {
            int same = sameBiomeNeighbours(lattice, layout, biome.id(), cell);
            sameNeighbourSides += same;
            thinCells += same < ShapeLimits.SAME_REGION_NEIGHBOURS ? 1 : 0;
        }
        int perimeter = ShapeLimits.perimeter(region.size(), sameNeighbourSides / 2);
        int excess = ShapeLimits.perimeterExcess(biome.shape(), region.size(), perimeter);
        if (excess > 0) {
            violations.add(new LayoutViolation(RuleKind.SHAPE, biome.id(), regionName(region) + " has perimeter " + perimeter + ", " + excess + " beyond the " + biome.shape() + " limit"));
        }
        if (ShapeLimits.needsNeighbourRule(biome.shape(), graph.hexCount(biome.id())) && thinCells > 0) {
            violations.add(new LayoutViolation(RuleKind.SHAPE, biome.id(), regionName(region) + " has " + thinCells + " hexes with fewer than " + ShapeLimits.SAME_REGION_NEIGHBOURS + " same-biome neighbours"));
        }
    }

    private static void checkRequirement(HexLattice lattice, WorldLayout layout, BiomeId biome, List<Integer> region, Requirement requirement, List<LayoutViolation> violations) {
        for (int cell : region) {
            if (touchesAny(lattice, layout, cell, requirement.alternatives())) {
                return;
            }
        }
        violations.add(new LayoutViolation(RuleKind.REQUIREMENT, biome, regionName(region) + " touches none of " + requirement.alternatives()));
    }

    private static boolean touchesAny(HexLattice lattice, WorldLayout layout, int cell, List<BiomeId> alternatives) {
        if (alternatives.contains(BiomeGraph.BORDER) && lattice.outsideEdgeCount(cell) > 0) {
            return true;
        }
        for (int neighbour : lattice.neighbours(cell)) {
            if (alternatives.contains(layout.biomeByCell().get(neighbour))) {
                return true;
            }
        }
        return false;
    }

    /** Each illegal contact is reported once, from its lower-numbered cell. */
    private static void checkContacts(BiomeGraph graph, HexLattice lattice, WorldLayout layout, int cell, List<LayoutViolation> violations) {
        BiomeId here = layout.biomeByCell().get(cell);
        for (int neighbour : lattice.neighbours(cell)) {
            BiomeId there = layout.biomeByCell().get(neighbour);
            if (cell < neighbour && !here.equals(there) && !graph.allowedNeighbours(here).contains(there)) {
                violations.add(new LayoutViolation(RuleKind.ADJACENCY, here, "touches " + there + " at cells " + cell + "/" + neighbour));
            }
        }
        if (lattice.outsideEdgeCount(cell) > 0 && !graph.borderNeighbours().contains(here)) {
            violations.add(new LayoutViolation(RuleKind.BORDER, here, "on the rim at cell " + cell));
        }
    }

    private static int sameBiomeNeighbours(HexLattice lattice, WorldLayout layout, BiomeId biome, int cell) {
        int same = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            same += layout.biomeByCell().get(neighbour).equals(biome) ? 1 : 0;
        }
        return same;
    }

    /** Connected patches of one biome, each listed in cell order, ordered by their lowest cell. */
    private static List<List<Integer>> regionsOf(HexLattice lattice, WorldLayout layout, BiomeId biome) {
        List<List<Integer>> regions = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int cell = 0; cell < layout.biomeByCell().size(); cell++) {
            if (layout.biomeByCell().get(cell).equals(biome) && !seen.contains(cell)) {
                regions.add(regionFrom(lattice, layout, biome, cell, seen));
            }
        }
        return regions;
    }

    /** The patch around the start cell, in cell order; its cells join the seen set. */
    private static List<Integer> regionFrom(HexLattice lattice, WorldLayout layout, BiomeId biome, int start, Set<Integer> seen) {
        Set<Integer> region = reachable(lattice, layout, biome, start);
        seen.addAll(region);
        return region.stream().sorted().toList();
    }

    private static String regionName(List<Integer> region) {
        return "region at cell " + region.get(0);
    }

    private static Set<Integer> reachable(HexLattice lattice, WorldLayout layout, BiomeId biome, int start) {
        Set<Integer> seen = new HashSet<>(List.of(start));
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        while (!frontier.isEmpty()) {
            for (int neighbour : lattice.neighbours(frontier.removeFirst())) {
                if (layout.biomeByCell().get(neighbour).equals(biome) && seen.add(neighbour)) {
                    frontier.addLast(neighbour);
                }
            }
        }
        return seen;
    }
}
