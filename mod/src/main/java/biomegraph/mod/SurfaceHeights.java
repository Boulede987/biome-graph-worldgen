package biomegraph.mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * The generator's surface height on a square grid of columns, from the noise step alone: each chunk
 * under the grid is filled on a detached chunk that the level never sees, so nothing is saved and a
 * changed relief shows without a new world. Structures do not bend this terrain.
 */
final class SurfaceHeights {

    private static final Aquifer.FluidStatus NO_FLUID = new Aquifer.FluidStatus(Integer.MIN_VALUE, Blocks.AIR.defaultBlockState());

    private SurfaceHeights() {
    }

    /** Heights row by row: {@code size} by {@code size} columns from the north-west corner, {@code step} blocks apart. */
    static int[] of(ServerLevel level, int minBlockX, int minBlockZ, int size, int step) {
        if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) {
            throw new IllegalStateException("the overworld generator is " + level.getChunkSource().getGenerator().getClass().getName() + ", not a noise generator");
        }
        int[] heights = new int[size * size];
        Grid grid = new Grid(minBlockX, minBlockZ, size, step, heights);
        List<CompletableFuture<Void>> fills = new ArrayList<>();
        int lastBlockX = minBlockX + (size - 1) * step;
        int lastBlockZ = minBlockZ + (size - 1) * step;
        for (int chunkZ = minBlockZ >> 4; chunkZ <= lastBlockZ >> 4; chunkZ++) {
            for (int chunkX = minBlockX >> 4; chunkX <= lastBlockX >> 4; chunkX++) {
                fills.add(fill(level, generator, new ChunkPos(chunkX, chunkZ), grid));
            }
        }
        try {
            CompletableFuture.allOf(fills.toArray(CompletableFuture[]::new)).join();
        } catch (CompletionException failed) {
            throw new IllegalStateException("could not fill the noise of the chunks under " + size + " by " + size + " columns from block "
                + minBlockX + ", " + minBlockZ + ", " + step + " blocks apart", failed.getCause());
        }
        return heights;
    }

    private static CompletableFuture<Void> fill(ServerLevel level, NoiseBasedChunkGenerator generator, ChunkPos position, Grid grid) {
        RandomState randomState = level.getChunkSource().randomState();
        NoiseGeneratorSettings settings = generator.generatorSettings().value();
        ProtoChunk chunk = new ProtoChunk(position, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        chunk.getOrCreateNoiseChunk(access -> NoiseChunk.forChunk(access, randomState, NoStructures.INSTANCE, settings, (blockX, blockY, blockZ) -> NO_FLUID, Blender.empty()));
        return generator.fillFromNoise(Blender.empty(), randomState, level.structureManager(), chunk).thenAccept(grid::copyFrom);
    }

    /** The grid columns a filled chunk covers, copied out so the chunk can go. */
    private record Grid(int minBlockX, int minBlockZ, int size, int step, int[] heights) {

        void copyFrom(ChunkAccess chunk) {
            ChunkPos position = chunk.getPos();
            for (int row = 0; row < size; row++) {
                int blockZ = minBlockZ + row * step;
                if (blockZ >> 4 == position.z) {
                    copyRow(chunk, position, row, blockZ);
                }
            }
        }

        private void copyRow(ChunkAccess chunk, ChunkPos position, int row, int blockZ) {
            for (int column = 0; column < size; column++) {
                int blockX = minBlockX + column * step;
                if (blockX >> 4 == position.x) {
                    heights[row * size + column] = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, blockX & 15, blockZ & 15) + 1;
                }
            }
        }
    }

    /** Structures add nothing to the density here. */
    private enum NoStructures implements DensityFunctions.BeardifierOrMarker {
        INSTANCE;

        private static final KeyDispatchDataCodec<NoStructures> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

        @Override
        public double compute(FunctionContext context) {
            return 0;
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            Arrays.fill(values, 0);
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return 0;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }
}
