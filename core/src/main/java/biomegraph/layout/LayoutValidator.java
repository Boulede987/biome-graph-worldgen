package biomegraph.layout;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/**
 * Checks a finished layout against every rule, written apart from the builder so a builder bug
 * cannot hide its own mistakes. Each biome is one connected region.
 */
public final class LayoutValidator {

    private LayoutValidator() {
    }

    public static List<LayoutViolation> violations(HexGraph graph, WorldLayout layout) {
        HexLattice lattice = HexLattice.of(layout.radius());
        requireKnownBiomes(graph, lattice, layout);
        List<LayoutViolation> violations = new ArrayList<>();
        for (BiomeNode biome : graph.biomes()) {
            checkRegion(graph, lattice, layout, biome, violations);
        }
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            checkContacts(graph.graph(), lattice, layout, cell, violations);
        }
        return violations;
    }

    private static void requireKnownBiomes(HexGraph graph, HexLattice lattice, WorldLayout layout) {
        if (layout.biomeByCell().size() != lattice.cellCount()) {
            throw new IllegalArgumentException("layout has " + layout.biomeByCell().size() + " cells, radius " + layout.radius() + " needs " + lattice.cellCount());
        }
        Set<BiomeId> known = new HashSet<>();
        graph.biomes().forEach(biome -> known.add(biome.id()));
        for (BiomeId biome : layout.biomeByCell()) {
            if (!known.contains(biome)) {
                throw new IllegalArgumentException("layout uses " + biome + ", which is not in the graph");
            }
        }
    }

    private static void checkRegion(HexGraph graph, HexLattice lattice, WorldLayout layout, BiomeNode biome, List<LayoutViolation> violations) {
        List<Integer> cells = cellsOf(biome.id(), layout);
        HexCountRange range = graph.hexCount(biome.id());
        if (cells.size() < Math.max(1, range.min()) || cells.size() > range.max()) {
            violations.add(new LayoutViolation(RuleKind.SIZE, biome.id(), "covers " + cells.size() + " hexes, allowed " + range.min() + ".." + range.max()));
        }
        if (cells.isEmpty()) {
            return;
        }
        if (reachable(lattice, layout, biome.id(), cells.get(0)).size() != cells.size()) {
            violations.add(new LayoutViolation(RuleKind.CONNECTIVITY, biome.id(), "split into several regions"));
        }
        checkShape(graph, lattice, layout, biome, cells, violations);
        biome.requirements().forEach(requirement -> checkRequirement(lattice, layout, biome.id(), cells, requirement, violations));
    }

    private static void checkShape(HexGraph graph, HexLattice lattice, WorldLayout layout, BiomeNode biome, List<Integer> cells, List<LayoutViolation> violations) {
        int sameNeighbourSides = 0;
        int thinCells = 0;
        for (int cell : cells) {
            int same = sameBiomeNeighbours(lattice, layout, biome.id(), cell);
            sameNeighbourSides += same;
            thinCells += same < ShapeLimits.SAME_REGION_NEIGHBOURS ? 1 : 0;
        }
        int perimeter = ShapeLimits.perimeter(cells.size(), sameNeighbourSides / 2);
        int excess = ShapeLimits.perimeterExcess(biome.shape(), cells.size(), perimeter);
        if (excess > 0) {
            violations.add(new LayoutViolation(RuleKind.SHAPE, biome.id(), "perimeter " + perimeter + " is " + excess + " outside the " + biome.shape() + " limit"));
        }
        if (ShapeLimits.needsNeighbourRule(biome.shape(), graph.hexCount(biome.id())) && thinCells > 0) {
            violations.add(new LayoutViolation(RuleKind.SHAPE, biome.id(), thinCells + " hexes have fewer than " + ShapeLimits.SAME_REGION_NEIGHBOURS + " same-biome neighbours"));
        }
    }

    private static void checkRequirement(HexLattice lattice, WorldLayout layout, BiomeId biome, List<Integer> cells, Requirement requirement, List<LayoutViolation> violations) {
        for (int cell : cells) {
            if (touchesAny(lattice, layout, cell, requirement.alternatives())) {
                return;
            }
        }
        violations.add(new LayoutViolation(RuleKind.REQUIREMENT, biome, "touches none of " + requirement.alternatives()));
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

    private static List<Integer> cellsOf(BiomeId biome, WorldLayout layout) {
        List<Integer> cells = new ArrayList<>();
        for (int cell = 0; cell < layout.biomeByCell().size(); cell++) {
            if (layout.biomeByCell().get(cell).equals(biome)) {
                cells.add(cell);
            }
        }
        return cells;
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
