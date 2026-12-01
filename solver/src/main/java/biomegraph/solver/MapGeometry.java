package biomegraph.solver;

import biomegraph.hex.HexLattice;

/** Counts of the hexagon map the relaxation needs: hexes, lattice edges inside, sides on the edge, rim hexes. */
record MapGeometry(int radius, int cells, int internalEdges, int outsideEdges, int rimCells) {

    private static final int RIM_DISTANCE = 1;

    static MapGeometry of(int radius) {
        HexLattice lattice = HexLattice.of(radius);
        int neighbourSides = 0;
        int outsideEdges = 0;
        int rimCells = 0;
        for (int cell = 0; cell < lattice.cellCount(); cell++) {
            neighbourSides += lattice.neighbours(cell).length;
            outsideEdges += lattice.outsideEdgeCount(cell);
            rimCells += lattice.distanceFromOutside(cell) == RIM_DISTANCE ? 1 : 0;
        }
        return new MapGeometry(radius, lattice.cellCount(), neighbourSides / 2, outsideEdges, rimCells);
    }
}
