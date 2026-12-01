package biomegraph.solver;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import com.google.ortools.sat.CpModel;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** The relaxation's quantities read off a real world, to fix into the model and check it accepts them. */
final class LayoutFacts {

    private static final int NO_DEPTH = Integer.MAX_VALUE;
    private static final int RIM_DISTANCE = 1;

    private final int[] copies;
    private final int[] area;
    private final int[] inner;
    private final int[] outside;
    private final int[] rimCells;
    private final int[] depth;
    private final int[][] edges;

    private LayoutFacts(int biomeCount) {
        copies = new int[biomeCount];
        area = new int[biomeCount];
        inner = new int[biomeCount];
        outside = new int[biomeCount];
        rimCells = new int[biomeCount];
        depth = new int[biomeCount];
        Arrays.fill(depth, NO_DEPTH);
        edges = new int[biomeCount][biomeCount];
    }

    static LayoutFacts of(HexGraph graph, HexLattice lattice, WorldLayout layout) {
        List<BiomeNode> biomes = graph.biomes();
        if (layout.biomeByCell().size() != lattice.cellCount()) {
            throw new IllegalArgumentException("layout has " + layout.biomeByCell().size() + " cells, lattice has " + lattice.cellCount());
        }
        int[] biomeByCell = layout.biomeByCell().stream().mapToInt(biome -> indexOf(biomes, biome)).toArray();
        LayoutFacts facts = new LayoutFacts(biomes.size());
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            facts.countCell(lattice, biomeByCell, cell);
        }
        facts.countRegions(lattice, biomeByCell);
        facts.requireEveryBiomePresent(biomes);
        return facts;
    }

    void fixInto(RelaxationModel relaxation) {
        CpModel model = relaxation.model();
        RelaxationVariables variables = relaxation.variables();
        for (int biome = 0; biome < copies.length; biome++) {
            fixBiome(model, variables, biome);
        }
    }

    private void fixBiome(CpModel model, RelaxationVariables variables, int biome) {
        model.addEquality(variables.copies(biome), copies[biome]);
        model.addEquality(variables.area(biome), area[biome]);
        model.addEquality(variables.inner(biome), inner[biome]);
        model.addEquality(variables.outside(biome), outside[biome]);
        model.addEquality(variables.rimCells(biome), rimCells[biome]);
        model.addEquality(variables.depth(biome), depth[biome]);
        for (int other = biome + 1; other < copies.length; other++) {
            model.addEquality(variables.edges(biome, other), edges[biome][other]);
        }
    }

    private void requireEveryBiomePresent(List<BiomeNode> biomes) {
        for (int biome = 0; biome < area.length; biome++) {
            if (area[biome] == 0) {
                throw new IllegalArgumentException("layout lacks " + biomes.get(biome).id() + "; a valid world holds every biome");
            }
        }
    }

    private void countCell(HexLattice lattice, int[] biomeByCell, int cell) {
        int biome = biomeByCell[cell];
        area[biome]++;
        outside[biome] += lattice.outsideEdgeCount(cell);
        rimCells[biome] += lattice.distanceFromOutside(cell) == RIM_DISTANCE ? 1 : 0;
        depth[biome] = Math.min(depth[biome], lattice.distanceFromOutside(cell));
        for (int neighbour : lattice.neighbours(cell)) {
            countEdge(biome, biomeByCell[neighbour], cell < neighbour);
        }
    }

    /** Each lattice edge is seen from both cells; count it once, from the lower cell. */
    private void countEdge(int biome, int neighbourBiome, boolean fromLowerCell) {
        if (!fromLowerCell) {
            return;
        }
        if (biome == neighbourBiome) {
            inner[biome]++;
        } else {
            edges[Math.min(biome, neighbourBiome)][Math.max(biome, neighbourBiome)]++;
        }
    }

    private void countRegions(HexLattice lattice, int[] biomeByCell) {
        boolean[] seen = new boolean[biomeByCell.length];
        for (int cell = 0; cell < biomeByCell.length; cell++) {
            if (!seen[cell]) {
                copies[biomeByCell[cell]]++;
                markRegion(lattice, biomeByCell, cell, seen);
            }
        }
    }

    private static void markRegion(HexLattice lattice, int[] biomeByCell, int start, boolean[] seen) {
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        seen[start] = true;
        while (!frontier.isEmpty()) {
            int cell = frontier.removeFirst();
            for (int neighbour : lattice.neighbours(cell)) {
                if (!seen[neighbour] && biomeByCell[neighbour] == biomeByCell[cell]) {
                    seen[neighbour] = true;
                    frontier.addLast(neighbour);
                }
            }
        }
    }

    private static int indexOf(List<BiomeNode> biomes, BiomeId biome) {
        for (int index = 0; index < biomes.size(); index++) {
            if (biomes.get(index).id().equals(biome)) {
                return index;
            }
        }
        throw new IllegalArgumentException("layout holds " + biome + ", which the graph does not have");
    }
}
