package biomegraph.solver;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/**
 * One connected region per biome, enforced lazily. For each part of a split region: if any cell of
 * the part and any cell beyond its rim hold the biome, some rim cell must hold it too. Valid for
 * every layout, since a path from the part to beyond its rim crosses the rim.
 */
public final class ConnectivityConstraint implements ModelConstraint, LazyRule {

    @Override
    public void apply(ModelContext context) {
        context.lazyRules().add(this);
    }

    @Override
    public int addCuts(ModelContext context, WorldLayout layout) {
        int cuts = 0;
        for (int biome = 0; biome < context.cells().biomeCount(); biome++) {
            cuts += cutSplits(context, layout, biome);
        }
        return cuts;
    }

    private static int cutSplits(ModelContext context, WorldLayout layout, int biome) {
        List<Set<Integer>> parts = parts(context.lattice(), layout, context.cells().biome(biome));
        if (parts.size() < 2) {
            return 0;
        }
        parts.forEach(part -> addCut(context, biome, part));
        return parts.size();
    }

    private static void addCut(ModelContext context, int biome, Set<Integer> part) {
        CellAssignment cells = context.cells();
        Set<Integer> rim = rim(context.lattice(), part);
        List<Literal> clause = new ArrayList<>();
        for (int cell : rim) {
            if (cells.allows(cell, biome)) {
                clause.add(cells.literal(cell, biome));
            }
        }
        List<Integer> beyond = new ArrayList<>();
        for (int cell : cells.candidateCells(biome)) {
            if (!part.contains(cell) && !rim.contains(cell)) {
                beyond.add(cell);
            }
        }
        clause.add(anyHolds(context.model(), cells, biome, part).not());
        clause.add(anyHolds(context.model(), cells, biome, beyond).not());
        context.model().addBoolOr(clause.toArray(Literal[]::new));
    }

    /** A literal forced true when any of the cells holds the biome. */
    private static BoolVar anyHolds(CpModel model, CellAssignment cells, int biome, Iterable<Integer> cellsToWatch) {
        BoolVar any = model.newBoolVar("");
        for (int cell : cellsToWatch) {
            model.addImplication(cells.literal(cell, biome), any);
        }
        return any;
    }

    private static Set<Integer> rim(HexLattice lattice, Set<Integer> part) {
        Set<Integer> rim = new HashSet<>();
        for (int cell : part) {
            for (int neighbour : lattice.neighbours(cell)) {
                if (!part.contains(neighbour)) {
                    rim.add(neighbour);
                }
            }
        }
        return rim;
    }

    private static List<Set<Integer>> parts(HexLattice lattice, WorldLayout layout, BiomeId biome) {
        List<Set<Integer>> parts = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            if (layout.biomeByCell().get(cell).equals(biome) && !seen.contains(cell)) {
                Set<Integer> part = flood(lattice, layout, biome, cell);
                seen.addAll(part);
                parts.add(part);
            }
        }
        return parts;
    }

    private static Set<Integer> flood(HexLattice lattice, WorldLayout layout, BiomeId biome, int start) {
        Set<Integer> part = new HashSet<>(List.of(start));
        Deque<Integer> frontier = new ArrayDeque<>(List.of(start));
        while (!frontier.isEmpty()) {
            for (int neighbour : lattice.neighbours(frontier.removeFirst())) {
                if (layout.biomeByCell().get(neighbour).equals(biome) && part.add(neighbour)) {
                    frontier.addLast(neighbour);
                }
            }
        }
        return part;
    }
}
