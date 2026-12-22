package biomegraph.mod;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Flat placeholder terrain that shows the layout: stone, one block per biome on top, water over oceans.
 * No carvers, features or structures, so nothing hides the blocks.
 */
final class PlaceholderChunkGenerator extends ChunkGenerator {

    static final MapCodec<PlaceholderChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource))
        .apply(instance, instance.stable(PlaceholderChunkGenerator::new)));

    private static final int MIN_Y = -64;
    private static final int GEN_DEPTH = 384;
    private static final int SEA_LEVEL = 63;
    private static final int LAND_SURFACE_Y = 63;
    private static final int OCEAN_FLOOR_Y = 50;
    private static final int CHUNK_WIDTH = 16;

    private PlaceholderChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** Feature order needs the biome list, known only once the server generated its world; no feature is ever placed. */
    @Override
    public void validate() {
    }

    /** No structure set: the placeholder terrain must show only the layout. */
    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structureSets, RandomState randomState, long seed) {
        return ChunkGeneratorStructureState.createForFlat(randomState, seed, biomeSource, Stream.empty());
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structures, ChunkAccess chunk) {
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        for (int localX = 0; localX < CHUNK_WIDTH; localX++) {
            for (int localZ = 0; localZ < CHUNK_WIDTH; localZ++) {
                BlockState[] column = column(chunk.getPos().getMinBlockX() + localX, chunk.getPos().getMinBlockZ() + localZ);
                fillColumn(chunk, position, localX, localZ, column, oceanFloor, worldSurface);
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private static void fillColumn(ChunkAccess chunk, BlockPos.MutableBlockPos position, int localX, int localZ, BlockState[] column, Heightmap oceanFloor,
                                   Heightmap worldSurface) {
        for (int index = 0; index < column.length; index++) {
            int y = MIN_Y + index;
            chunk.setBlockState(position.set(localX, y, localZ), column[index], false);
            oceanFloor.update(localX, y, localZ, column[index]);
            worldSurface.update(localX, y, localZ, column[index]);
        }
    }

    /** Blocks from the bottom up to the top of the water or of the land; air above. */
    private static BlockState[] column(int blockX, int blockZ) {
        PlaceholderPalette.ColumnStyle style = ActiveWorld.current().styleAtBlock(blockX, blockZ);
        BlockState[] column = new BlockState[topY(style) - MIN_Y + 1];
        column[0] = Blocks.BEDROCK.defaultBlockState();
        for (int y = MIN_Y + 1; y <= topY(style); y++) {
            column[y - MIN_Y] = blockAt(y, style);
        }
        return column;
    }

    private static BlockState blockAt(int y, PlaceholderPalette.ColumnStyle style) {
        int surfaceY = surfaceY(style);
        if (y < surfaceY) {
            return Blocks.STONE.defaultBlockState();
        }
        return y == surfaceY ? style.surface() : Blocks.WATER.defaultBlockState();
    }

    private static int surfaceY(PlaceholderPalette.ColumnStyle style) {
        return style.ocean() ? OCEAN_FLOOR_Y : LAND_SURFACE_Y;
    }

    /** The highest filled block: the water's top over an ocean, the surface block elsewhere. */
    private static int topY(PlaceholderPalette.ColumnStyle style) {
        return style.ocean() ? SEA_LEVEL - 1 : LAND_SURFACE_Y;
    }

    /** One above the highest block the heightmap counts: the top block if it counts, else the solid surface below the water. */
    @Override
    public int getBaseHeight(int blockX, int blockZ, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        PlaceholderPalette.ColumnStyle style = ActiveWorld.current().styleAtBlock(blockX, blockZ);
        BlockState top = blockAt(topY(style), style);
        return (type.isOpaque().test(top) ? topY(style) : surfaceY(style)) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int blockX, int blockZ, LevelHeightAccessor level, RandomState randomState) {
        return new NoiseColumn(MIN_Y, column(blockX, blockZ));
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState randomState, BlockPos position) {
        lines.add("Biome graph hex: " + ActiveWorld.current().cellAtBlock(position.getX(), position.getZ()));
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
                             GenerationStep.Carving step) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
    }

    @Override
    public int getGenDepth() {
        return GEN_DEPTH;
    }

    @Override
    public int getSeaLevel() {
        return SEA_LEVEL;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }
}
