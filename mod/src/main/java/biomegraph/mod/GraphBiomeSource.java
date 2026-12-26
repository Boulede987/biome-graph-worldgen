package biomegraph.mod;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Each block column takes the biome of its hex in the {@link ActiveWorld}; height plays no part. */
final class GraphBiomeSource extends BiomeSource {

    static final MapCodec<GraphBiomeSource> CODEC = MapCodec.unit(GraphBiomeSource::new);

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    /** First read while the server creates its levels; PlaceholderChunkGenerator.validate keeps the single-player world screens from reading it earlier. */
    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return ActiveWorld.current().biomeHolders().stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        return ActiveWorld.current().biomeHolderAtBlock(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ));
    }
}
