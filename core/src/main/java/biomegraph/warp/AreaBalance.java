package biomegraph.warp;

import biomegraph.hex.HexLattice;

/**
 * The area each pair of neighbouring hexes trades so that every hex in the map gets back the area
 * moved corners took from or gave it. Solves the hex graph's Laplacian, {@code 6 p(h) - sum of the
 * neighbours' p = imbalance(h)}, with hexes beyond the map held at 0 (they are border and may absorb
 * any difference); the trade across a side is then the difference of its two hexes' potentials,
 * the smallest trades that even out every hex.
 */
final class AreaBalance {

    private static final int NEIGHBOURS = 6;
    /** Residual below this share of the imbalance: well under a square block per hex. */
    private static final double RELATIVE_TOLERANCE = 1e-12;
    private static final int ITERATIONS_PER_CELL = 4;

    private AreaBalance() {
    }

    /** Conjugate gradients: the matrix is symmetric positive definite (diagonally dominant, held at the rim). */
    static double[] potentials(HexLattice lattice, double[] imbalance) {
        int cells = lattice.cellCount();
        if (imbalance.length != cells) {
            throw new IllegalArgumentException("one imbalance per cell needed, " + cells + " cells, got " + imbalance.length);
        }
        double[] potential = new double[cells];
        double[] residual = imbalance.clone();
        double[] direction = residual.clone();
        double[] product = new double[cells];
        double residualSquared = dot(residual, residual);
        double target = RELATIVE_TOLERANCE * RELATIVE_TOLERANCE * Math.max(residualSquared, Double.MIN_NORMAL);
        int maximumIterations = ITERATIONS_PER_CELL * cells;
        for (int iteration = 0; iteration < maximumIterations && residualSquared > target; iteration++) {
            multiply(lattice, direction, product);
            double step = residualSquared / dot(direction, product);
            for (int cell = 0; cell < cells; cell++) {
                potential[cell] += step * direction[cell];
                residual[cell] -= step * product[cell];
            }
            double nextResidualSquared = dot(residual, residual);
            double turn = nextResidualSquared / residualSquared;
            for (int cell = 0; cell < cells; cell++) {
                direction[cell] = residual[cell] + turn * direction[cell];
            }
            residualSquared = nextResidualSquared;
        }
        if (residualSquared > target) {
            throw new IllegalStateException("area balance did not converge in " + maximumIterations + " iterations over " + cells
                + " cells: residual " + Math.sqrt(residualSquared) + ", target " + Math.sqrt(target));
        }
        return potential;
    }

    private static void multiply(HexLattice lattice, double[] vector, double[] product) {
        for (int cell = 0; cell < vector.length; cell++) {
            product[cell] = NEIGHBOURS * vector[cell] - neighbourSum(lattice, vector, cell);
        }
    }

    private static double neighbourSum(HexLattice lattice, double[] vector, int cell) {
        double sum = 0;
        for (int neighbour : lattice.neighbours(cell)) {
            sum += vector[neighbour];
        }
        return sum;
    }

    private static double dot(double[] first, double[] second) {
        double sum = 0;
        for (int index = 0; index < first.length; index++) {
            sum += first[index] * second[index];
        }
        return sum;
    }
}
