package biomegraph.solver;

import java.util.List;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.LinearExprBuilder;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;

/**
 * Per-biome counts of a world without hex positions, tied by identities every world satisfies: each
 * hex has 6 sides, each lattice edge lies inside one biome, between two biomes, or on the map edge.
 * No rule of the graph is used here.
 */
public final class RelaxationVariables {

    private static final int HEX_SIDES = 6;
    private static final int SIDES_PER_INTERNAL_EDGE = 2;
    private static final int MOST_OUTSIDE_EDGES_PER_RIM_HEX = 3;
    private static final int SIDES_PER_RIM_HEX = 2;
    /** Each of the 6 corners has one map-edge side more than other rim hexes. */
    private static final int CORNER_EXTRA_SIDES = 6;
    private static final int RIM_DEPTH = 1;
    private static final int FIRST_INNER_DEPTH = 2;
    /** The centre hex of a radius-R map is R + 1 steps from the outside. */
    private static final int CENTRE_DEPTH_BEYOND_RADIUS = 1;

    private final List<BiomeNode> biomes;
    private final IntVar[] copies;
    private final IntVar[] area;
    private final IntVar[] inner;
    private final IntVar[] outside;
    private final IntVar[] rimCells;
    private final IntVar[] perimeter;
    private final IntVar[] depth;
    private final BoolVar[] onRim;
    private final IntVar[][] edges;
    private final BoolVar[][] contact;

    private RelaxationVariables(List<BiomeNode> biomes) {
        this.biomes = List.copyOf(biomes);
        int count = biomes.size();
        copies = new IntVar[count];
        area = new IntVar[count];
        inner = new IntVar[count];
        outside = new IntVar[count];
        rimCells = new IntVar[count];
        perimeter = new IntVar[count];
        depth = new IntVar[count];
        onRim = new BoolVar[count];
        edges = new IntVar[count][count];
        contact = new BoolVar[count][count];
    }

    static RelaxationVariables define(CpModel model, List<BiomeNode> biomes, MapGeometry map) {
        RelaxationVariables variables = new RelaxationVariables(biomes);
        for (int biome = 0; biome < biomes.size(); biome++) {
            variables.defineBiome(model, biome, map);
        }
        for (int biome = 0; biome < biomes.size(); biome++) {
            for (int other = biome + 1; other < biomes.size(); other++) {
                variables.definePair(model, biome, other, map);
            }
        }
        for (int biome = 0; biome < biomes.size(); biome++) {
            variables.balanceSides(model, biome);
        }
        variables.addTotals(model, map);
        return variables;
    }

    public int biomeCount() {
        return biomes.size();
    }

    public BiomeNode biome(int biome) {
        return biomes.get(biome);
    }

    public int indexOf(BiomeId id) {
        for (int index = 0; index < biomes.size(); index++) {
            if (biomes.get(index).id().equals(id)) {
                return index;
            }
        }
        throw new IllegalArgumentException("no biome " + id + " in the graph");
    }

    /** Regions of the biome: connected patches. */
    public IntVar copies(int biome) {
        return copies[biome];
    }

    public IntVar area(int biome) {
        return area[biome];
    }

    /** Lattice edges with this biome on both sides. */
    public IntVar inner(int biome) {
        return inner[biome];
    }

    /** Sides of this biome's hexes on the map edge. */
    public IntVar outside(int biome) {
        return outside[biome];
    }

    public IntVar rimCells(int biome) {
        return rimCells[biome];
    }

    /** Total outline of the biome's regions: sides not shared with the same biome. */
    public IntVar perimeter(int biome) {
        return perimeter[biome];
    }

    /** Distance from the outside of the biome's closest hex; 1 is the rim. */
    public IntVar depth(int biome) {
        return depth[biome];
    }

    public BoolVar onRim(int biome) {
        return onRim[biome];
    }

    public IntVar edges(int first, int second) {
        requireDistinct(first, second);
        return edges[Math.min(first, second)][Math.max(first, second)];
    }

    public BoolVar contact(int first, int second) {
        requireDistinct(first, second);
        return contact[Math.min(first, second)][Math.max(first, second)];
    }

    /** Copies of one biome never touch: there is no edge or contact of a biome with itself. */
    private static void requireDistinct(int first, int second) {
        if (first == second) {
            throw new IllegalArgumentException("biome " + first + " has no edges with itself; inner edges are counted apart");
        }
    }

    private void defineBiome(CpModel model, int biome, MapGeometry map) {
        String name = biomes.get(biome).id().toString();
        copies[biome] = model.newIntVar(1, map.cells(), "copies " + name);
        area[biome] = model.newIntVar(1, map.cells(), "area " + name);
        inner[biome] = model.newIntVar(0, map.internalEdges(), "inner " + name);
        outside[biome] = model.newIntVar(0, map.outsideEdges(), "outside " + name);
        rimCells[biome] = model.newIntVar(0, map.rimCells(), "rim cells " + name);
        perimeter[biome] = model.newIntVar(0, (long) HEX_SIDES * map.cells(), "perimeter " + name);
        depth[biome] = model.newIntVar(RIM_DEPTH, map.radius() + CENTRE_DEPTH_BEYOND_RADIUS, "depth " + name);
        onRim[biome] = model.newBoolVar("on rim " + name);
        model.addLessOrEqual(copies[biome], area[biome]);
        model.addLessOrEqual(rimCells[biome], area[biome]);
        model.addEquality(perimeter[biome], LinearExpr.newBuilder().addTerm(area[biome], HEX_SIDES).addTerm(inner[biome], -SIDES_PER_INTERNAL_EDGE));
        linkRim(model, biome, map);
    }

    /** On the rim iff it has rim hexes iff it has map-edge sides; a rim hex has 2 such sides, a corner 3. */
    private void linkRim(CpModel model, int biome, MapGeometry map) {
        model.addLessOrEqual(LinearExpr.term(rimCells[biome], 1), LinearExpr.term(onRim[biome], map.rimCells()));
        model.addGreaterOrEqual(rimCells[biome], onRim[biome]);
        model.addGreaterOrEqual(outside[biome], LinearExpr.term(rimCells[biome], SIDES_PER_RIM_HEX));
        model.addLessOrEqual(outside[biome], LinearExpr.affine(rimCells[biome], SIDES_PER_RIM_HEX, CORNER_EXTRA_SIDES));
        model.addLessOrEqual(outside[biome], LinearExpr.term(rimCells[biome], MOST_OUTSIDE_EDGES_PER_RIM_HEX));
        model.addEquality(depth[biome], RIM_DEPTH).onlyEnforceIf(onRim[biome]);
        model.addGreaterOrEqual(depth[biome], FIRST_INNER_DEPTH).onlyEnforceIf(onRim[biome].not());
    }

    private void definePair(CpModel model, int first, int second, MapGeometry map) {
        String name = biomes.get(first).id() + " / " + biomes.get(second).id();
        edges[first][second] = model.newIntVar(0, map.internalEdges(), "edges " + name);
        contact[first][second] = model.newBoolVar("contact " + name);
        model.addLessOrEqual(LinearExpr.term(edges[first][second], 1), LinearExpr.term(contact[first][second], map.internalEdges()));
        model.addGreaterOrEqual(edges[first][second], contact[first][second]);
    }

    /** 6 * area = 2 * inner + cross edges + map-edge sides. */
    private void balanceSides(CpModel model, int biome) {
        LinearExprBuilder sides = LinearExpr.newBuilder().addTerm(inner[biome], SIDES_PER_INTERNAL_EDGE).add(outside[biome]);
        addCrossEdges(biome, sides);
        model.addEquality(LinearExpr.term(area[biome], HEX_SIDES), sides);
    }

    private void addCrossEdges(int biome, LinearExprBuilder sides) {
        for (int other = 0; other < biomes.size(); other++) {
            if (other != biome) {
                sides.add(edges(biome, other));
            }
        }
    }

    /** The biome's inner edges and its edges to higher-numbered biomes, so each lattice edge counts once. */
    private void addEdgesFrom(int biome, LinearExprBuilder latticeEdges) {
        latticeEdges.add(inner[biome]);
        for (int other = biome + 1; other < biomes.size(); other++) {
            latticeEdges.add(edges[biome][other]);
        }
    }

    private void addTotals(CpModel model, MapGeometry map) {
        LinearExprBuilder latticeEdges = LinearExpr.newBuilder();
        for (int biome = 0; biome < biomes.size(); biome++) {
            addEdgesFrom(biome, latticeEdges);
        }
        model.addEquality(latticeEdges, map.internalEdges());
        model.addEquality(LinearExpr.sum(outside), map.outsideEdges());
        model.addEquality(LinearExpr.sum(rimCells), map.rimCells());
        model.addEquality(LinearExpr.sum(area), map.cells());
    }
}
