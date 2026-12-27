package biomegraph.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * A relief: a biome's terrain form as a self-contained density. Across a border its finished terrain
 * mixes over {@code blend_blocks} with the neighbour's. With {@code rise_blocks} above 0 it rises out of
 * its non-rising neighbours, squashed toward their {@code base_height} at the border. Its density is
 * stretched vertically by {@code height_scale} about its own {@code base_height}, so a relief can be
 * made taller or lower and keep its shape. Datapacks define one as a density function of type
 * {@code biomegraphworldgen:relief}.
 */
record ReliefFunction(DensityFunction density, int blendBlocks, int riseBlocks, int baseHeight, double heightScale) implements DensityFunction {

    /** Far past any region border a relief could need to soften. */
    private static final int MAX_BLOCKS = 512;
    /** Overworld build height, as this mod's dimension type raises it. */
    private static final int MIN_BASE_HEIGHT = -64;
    private static final int MAX_BASE_HEIGHT = 1023;
    /** Past these a relief is a wall or a film, not a terrain form. */
    private static final double MIN_HEIGHT_SCALE = 0.1;
    private static final double MAX_HEIGHT_SCALE = 4;
    private static final double UNSCALED = 1;
    static final MapCodec<ReliefFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density").forGetter(ReliefFunction::density),
        Codec.intRange(0, MAX_BLOCKS).fieldOf("blend_blocks").forGetter(ReliefFunction::blendBlocks),
        Codec.intRange(0, MAX_BLOCKS).optionalFieldOf("rise_blocks", 0).forGetter(ReliefFunction::riseBlocks),
        Codec.intRange(MIN_BASE_HEIGHT, MAX_BASE_HEIGHT).fieldOf("base_height").forGetter(ReliefFunction::baseHeight),
        Codec.doubleRange(MIN_HEIGHT_SCALE, MAX_HEIGHT_SCALE).optionalFieldOf("height_scale", UNSCALED).forGetter(ReliefFunction::heightScale)
    ).apply(instance, ReliefFunction::new));
    private static final KeyDispatchDataCodec<ReliefFunction> DISPATCH = KeyDispatchDataCodec.of(CODEC);

    @Override
    public double compute(FunctionContext context) {
        if (unscaled()) {
            return density.compute(context);
        }
        int sampledY = (int) Math.round(baseHeight + (context.blockY() - baseHeight) / heightScale);
        return density.compute(new DetachedPoint(context.blockX(), sampledY, context.blockZ(), context.getBlender()));
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        if (unscaled()) {
            density.fillArray(values, provider);
            return;
        }
        provider.fillAllDirectly(values, this);
    }

    private boolean unscaled() {
        return heightScale == UNSCALED;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ReliefFunction(density.mapAll(visitor), blendBlocks, riseBlocks, baseHeight, heightScale));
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
