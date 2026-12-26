package biomegraph.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * A relief: a density function a biome's regions may take, with the width over which it blends into
 * its neighbours. Datapacks define one as a density function of type {@code biomegraphworldgen:relief}.
 */
record ReliefFunction(DensityFunction density, int blendBlocks) implements DensityFunction {

    /** Far past any region border a relief could need to soften. */
    private static final int MAX_BLEND_BLOCKS = 512;
    static final MapCodec<ReliefFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density").forGetter(ReliefFunction::density),
        Codec.intRange(0, MAX_BLEND_BLOCKS).fieldOf("blend_blocks").forGetter(ReliefFunction::blendBlocks)
    ).apply(instance, ReliefFunction::new));
    private static final KeyDispatchDataCodec<ReliefFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);

    @Override
    public double compute(FunctionContext context) {
        return density.compute(context);
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        density.fillArray(values, provider);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ReliefFunction(density.mapAll(visitor), blendBlocks));
    }

    @Override
    public double minValue() {
        return density.minValue();
    }

    @Override
    public double maxValue() {
        return density.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return DISPATCH;
    }
}
