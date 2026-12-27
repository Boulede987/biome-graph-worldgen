package biomegraph.mod;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;

import biomegraph.warp.ReliefColumn;
import biomegraph.warp.ReliefWeights;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The terrain's density: each relief's density weighed by its {@link ReliefWeights} at the column, a
 * rising relief read at its squashed height. Written in the noise settings inside an interpolated
 * marker, so it is computed at cell corners only. Wiring fills in every registered relief, since the
 * world map that says which ones the world uses is made only later, on first demand.
 */
final class ReliefBlend implements DensityFunction {

    static final MapCodec<ReliefBlend> CODEC = MapCodec.unit(() -> new ReliefBlend(List.of()));
    private static final KeyDispatchDataCodec<ReliefBlend> DISPATCH = KeyDispatchDataCodec.of(CODEC);
    /** Bounds before wiring, when no relief is known yet; wide enough for any vanilla density. */
    private static final double UNWIRED_BOUND = 1_000_000;

    /** In registered relief order, as {@link ActiveWorld#reliefWeights()} lists them. */
    private final List<DensityFunction> reliefs;
    private final ThreadLocal<LastColumn> lastColumn;

    private ReliefBlend(List<DensityFunction> reliefs) {
        this.reliefs = List.copyOf(reliefs);
        this.lastColumn = ThreadLocal.withInitial(() -> new LastColumn(reliefs.size()));
    }

    @Override
    public double compute(FunctionContext context) {
        ReliefColumn column = lastColumn.get().at(context.blockX(), context.blockZ());
        double density = 0;
        for (int relief = 0; relief < column.reliefCount(); relief++) {
            density += weightedDensity(context, column, relief);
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
    private double weightedDensity(FunctionContext context, ReliefColumn column, int relief) {
        double weight = column.weight(relief);
        if (weight == 0) {
            return 0;
        }
        int sampledY = (int) Math.round(column.sampledHeight(relief, context.blockY()));
        return weight * reliefs.get(relief).compute(new DetachedPoint(context.blockX(), sampledY, context.blockZ(), context.getBlender()));
    }

    /** What the reliefs give the last column asked for: vanilla asks a column's cells one after another. */
    private static final class LastColumn {

        /** No column asked for yet. */
        private static final int NO_COLUMN = Integer.MIN_VALUE;

        private final ReliefColumn column;
        private int blockX = NO_COLUMN;
        private int blockZ = NO_COLUMN;

        LastColumn(int reliefCount) {
            this.column = new ReliefColumn(reliefCount);
        }

        ReliefColumn at(int columnX, int columnZ) {
            if (columnX != blockX || columnZ != blockZ) {
                ActiveWorld.current().reliefWeights().at(columnX, columnZ, column);
                blockX = columnX;
                blockZ = columnZ;
            }
            return column;
        }
    }
}
