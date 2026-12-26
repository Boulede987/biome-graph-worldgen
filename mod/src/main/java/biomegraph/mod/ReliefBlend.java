package biomegraph.mod;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;

import biomegraph.warp.ReliefWeights;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The terrain's density: each relief's density weighed by its {@link ReliefWeights} at
 * the column. Written in the noise settings without arguments; wiring fills in every registered relief,
 * since the world map that says which ones the world uses is made only later, on first demand.
 */
final class ReliefBlend implements DensityFunction {

    static final MapCodec<ReliefBlend> CODEC = MapCodec.unit(() -> new ReliefBlend(List.of()));
    private static final KeyDispatchDataCodec<ReliefBlend> DISPATCH = KeyDispatchDataCodec.of(CODEC);
    /** Bounds before wiring, when no relief is known yet; wide enough for any vanilla density. */
    private static final double UNWIRED_BOUND = 1_000_000;

    /** In registered relief order, as {@link ActiveWorld#reliefWeights()} lists them. */
    private final List<DensityFunction> reliefs;
    private final ThreadLocal<ColumnWeights> columnWeights;

    private ReliefBlend(List<DensityFunction> reliefs) {
        this.reliefs = List.copyOf(reliefs);
        this.columnWeights = ThreadLocal.withInitial(() -> new ColumnWeights(reliefs.size()));
    }

    @Override
    public double compute(FunctionContext context) {
        double[] weights = columnWeights.get().at(context.blockX(), context.blockZ());
        double density = 0;
        for (int relief = 0; relief < weights.length; relief++) {
            density += weightedDensity(context, weights[relief], relief);
        }
        return density;
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        provider.fillAllDirectly(values, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        List<DensityFunction> source = reliefs.isEmpty() ? List.copyOf(ActiveWorld.registeredReliefs().values()) : reliefs;
        List<DensityFunction> mapped = new ArrayList<>(source.size());
        for (DensityFunction relief : source) {
            mapped.add(relief.mapAll(visitor));
        }
        return visitor.apply(new ReliefBlend(mapped));
    }

    @Override
    public double minValue() {
        return reliefs.isEmpty() ? -UNWIRED_BOUND : reliefs.stream().mapToDouble(DensityFunction::minValue).min().getAsDouble();
    }

    @Override
    public double maxValue() {
        return reliefs.isEmpty() ? UNWIRED_BOUND : reliefs.stream().mapToDouble(DensityFunction::maxValue).max().getAsDouble();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DISPATCH;
    }

    /** A relief that does not reach the column costs nothing to skip. */
    private double weightedDensity(FunctionContext context, double weight, int relief) {
        return weight == 0 ? 0 : weight * reliefs.get(relief).compute(context);
    }

    /** The weights of the last column asked for: vanilla asks a column's cells one after another. */
    private static final class ColumnWeights {

        private final double[] weights;
        private int blockX = Integer.MIN_VALUE;
        private int blockZ = Integer.MIN_VALUE;

        ColumnWeights(int reliefCount) {
            this.weights = new double[reliefCount];
        }

        double[] at(int columnX, int columnZ) {
            if (columnX != blockX || columnZ != blockZ) {
                fill(columnX, columnZ);
            }
            return weights;
        }

        private void fill(int columnX, int columnZ) {
            ReliefWeights reliefWeights = ActiveWorld.current().reliefWeights();
            if (reliefWeights.order().size() != weights.length) {
                throw new IllegalStateException("the relief blend was wired with " + weights.length + " reliefs, the world map weighs "
                    + reliefWeights.order().size() + " " + reliefWeights.order());
            }
            reliefWeights.at(columnX, columnZ, weights);
            blockX = columnX;
            blockZ = columnZ;
        }
    }
}
