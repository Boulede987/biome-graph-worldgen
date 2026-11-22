package biomegraph.solver;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexCountRange;
import biomegraph.hex.HexLattice;
import biomegraph.hex.HexUnits;

/** Test-only check of a solved layout, written apart from the model: presence, size, one connected region, legal contacts. */
final class LayoutValidator {

    private LayoutValidator() {
    }

    static List<String> violations(BiomeGraph graph, WorldLayout layout) {
        HexLattice lattice = HexLattice.of(layout.radius());
        List<String> violations = new ArrayList<>();
        for (BiomeNode biome : graph.biomes()) {
            checkBiome(biome, lattice, layout, violations);
        }
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            checkContacts(graph, lattice, layout, cell, violations);
        }
        return violations;
    }

    private static void checkBiome(BiomeNode biome, HexLattice lattice, WorldLayout layout, List<String> violations) {
        List<Integer> cells = cellsOf(biome.id(), layout);
        HexCountRange range = HexUnits.hexCount(biome.width());
        if (cells.size() < Math.max(1, range.min()) || cells.size() > range.max()) {
            violations.add(biome.id() + " covers " + cells.size() + " hexes, allowed " + range.min() + ".." + range.max());
        }
        if (!cells.isEmpty() && reachable(cells.get(0), biome.id(), lattice, layout).size() != cells.size()) {
            violations.add(biome.id() + " is split into several regions");
        }
    }

    private static void checkContacts(BiomeGraph graph, HexLattice lattice, WorldLayout layout, int cell, List<String> violations) {
        BiomeId here = layout.biomeByCell().get(cell);
        for (int neighbour : lattice.neighbours(cell)) {
            BiomeId there = layout.biomeByCell().get(neighbour);
            if (!here.equals(there) && !graph.allowedNeighbours(here).contains(there)) {
                violations.add(here + " touches " + there + " at cells " + cell + "/" + neighbour);
            }
        }
        if (lattice.outsideEdgeCount(cell) > 0 && !graph.borderNeighbours().contains(here)) {
            violations.add(here + " touches the border at cell " + cell);
        }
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

    private static Set<Integer> reachable(int start, BiomeId biome, HexLattice lattice, WorldLayout layout) {
        Set<Integer> seen = new HashSet<>(List.of(start));
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        while (!frontier.isEmpty()) {
            int cell = frontier.removeFirst();
            for (int neighbour : lattice.neighbours(cell)) {
                if (layout.biomeByCell().get(neighbour).equals(biome) && seen.add(neighbour)) {
                    frontier.addLast(neighbour);
                }
            }
        }
        return seen;
    }
}
