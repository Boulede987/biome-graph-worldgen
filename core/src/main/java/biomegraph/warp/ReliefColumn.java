package biomegraph.warp;

/**
 * What each relief gives one block column, one entry per relief in {@link ReliefWeights#order()}: its
 * weight, and the vertical squash its density is sampled with. A relief sampled at height y reads its
 * density at {@code base + (y - base) / scale}; a scale of 1 leaves it as it is.
 */
public final class ReliefColumn {

    private final double[] weights;
    private final double[] scales;
    private final double[] bases;

    public ReliefColumn(int reliefCount) {
        this.weights = new double[reliefCount];
        this.scales = new double[reliefCount];
        this.bases = new double[reliefCount];
    }

    public int reliefCount() {
        return weights.length;
    }

    public double weight(int relief) {
        return weights[relief];
    }

    public double scale(int relief) {
        return scales[relief];
    }

    public double base(int relief) {
        return bases[relief];
    }

    /** The height a relief's density is read at for height {@code blockY} of this column. */
    public double sampledHeight(int relief, double blockY) {
        return bases[relief] + (blockY - bases[relief]) / scales[relief];
    }

    void set(int relief, double weight, double scale, double base) {
        weights[relief] = weight;
        scales[relief] = scale;
        bases[relief] = base;
    }

    void normaliseWeights(double total) {
        for (int relief = 0; relief < weights.length; relief++) {
            weights[relief] /= total;
        }
    }
}
