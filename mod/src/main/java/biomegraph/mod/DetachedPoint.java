package biomegraph.mod;

import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * A point detached from the chunk, possibly at a moved height. Inside the relief blend's own
 * interpolation the chunk's context would make the reliefs' inner interpolators return stale cell
 * values; for any other context vanilla's caches compute directly.
 */
record DetachedPoint(int blockX, int blockY, int blockZ, Blender blender) implements FunctionContext {

    @Override
    public Blender getBlender() {
        return blender;
    }
}
