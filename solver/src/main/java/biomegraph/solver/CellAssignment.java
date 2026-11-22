package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/**
 * x[cell, biome]: exactly one biome per cell. A biome gets no variable in cells nearer the edge than
 * its depth (a sound consequence of the border list and allowed pairs), which shrinks the model.
 * Every biome is present: its cell count is at least 1.
 */
public final class CellAssignment {

    private final CpModel model;
    private final List<BiomeId> biomes;
    private final BoolVar[][] literals;
    private final IntVar[] sizes;

    private CellAssignment(CpModel model, List<BiomeId> biomes, BoolVar[][] literals, IntVar[] sizes) {
        this.model = model;
        this.biomes = biomes;
        this.literals = literals;
        this.sizes = sizes;
    }

    static CellAssignment create(CpModel model, HexGraph graph, HexLattice lattice) {
        List<BiomeId> biomes = graph.biomes().stream().map(biome -> biome.id()).toList();
        BoolVar[][] literals = new BoolVar[lattice.cellCount()][biomes.size()];
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            createCell(model, graph, lattice, biomes, literals, cell);
        }
        IntVar[] sizes = new IntVar[biomes.size()];
        for (int biome = 0; biome < biomes.size(); biome++) {
            sizes[biome] = presentSize(model, literals, biome, biomes.get(biome));
        }
        return new CellAssignment(model, biomes, literals, sizes);
    }

    public int biomeCount() {
        return biomes.size();
    }

    public BiomeId biome(int biome) {
        return biomes.get(biome);
    }

    public int indexOf(BiomeId id) {
        int index = biomes.indexOf(id);
        if (index < 0) {
            throw new IllegalArgumentException("no biome " + id + " in the model");
        }
        return index;
    }

    public int cellCount() {
        return literals.length;
    }

    public boolean allows(int cell, int biome) {
        return literals[cell][biome] != null;
    }

    public BoolVar literal(int cell, int biome) {
        BoolVar literal = literals[cell][biome];
        if (literal == null) {
            throw new IllegalArgumentException(biomes.get(biome) + " cannot sit in cell " + cell + " (nearer the edge than its depth)");
        }
        return literal;
    }

    public int[] candidateCells(int biome) {
        return IntStream.range(0, literals.length).filter(cell -> allows(cell, biome)).toArray();
    }

    public IntVar size(int biome) {
        return sizes[biome];
    }

    /** Pins a cell to a biome; used by tests to pose a pattern. */
    public void force(int cell, BiomeId biome) {
        model.addEquality(literal(cell, indexOf(biome)), 1);
    }

    private static void createCell(CpModel model, HexGraph graph, HexLattice lattice, List<BiomeId> biomes, BoolVar[][] literals, int cell) {
        int distance = lattice.distanceFromOutside(cell);
        List<BoolVar> options = new ArrayList<>();
        for (int biome = 0; biome < biomes.size(); biome++) {
            if (graph.depth(biomes.get(biome)).orElse(Integer.MAX_VALUE) <= distance) {
                literals[cell][biome] = model.newBoolVar("x" + cell + "_" + biome);
                options.add(literals[cell][biome]);
            }
        }
        model.addExactlyOne(options.toArray(BoolVar[]::new));
    }

    private static IntVar presentSize(CpModel model, BoolVar[][] literals, int biome, BiomeId id) {
        List<BoolVar> cells = new ArrayList<>();
        for (BoolVar[] cellLiterals : literals) {
            if (cellLiterals[biome] != null) {
                cells.add(cellLiterals[biome]);
            }
        }
        IntVar size = model.newIntVar(1, Math.max(1, cells.size()), "size_" + id);
        model.addEquality(size, LinearExpr.sum(cells.toArray(BoolVar[]::new)));
        return size;
    }
}
