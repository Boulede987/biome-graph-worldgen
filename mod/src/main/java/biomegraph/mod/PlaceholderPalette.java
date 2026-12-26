package biomegraph.mod;

import java.util.HashMap;
import java.util.Map;

import biomegraph.graph.BiomeId;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

/** Each world-map biome's placeholder block, and whether it is an ocean (water above its floor). */
final class PlaceholderPalette {

    record ColumnStyle(BlockState surface, boolean ocean) {
    }

    private final Map<BiomeId, ColumnStyle> styles;

    private PlaceholderPalette(Map<BiomeId, ColumnStyle> styles) {
        this.styles = Map.copyOf(styles);
    }

    /** {@code blockNames}: each world-map biome's block id, as {@link biomegraph.terrain.PlaceholderBlocks} assigns them. */
    static PlaceholderPalette of(Map<BiomeId, String> blockNames, Map<BiomeId, Holder<Biome>> holders) {
        Map<BiomeId, ColumnStyle> styles = new HashMap<>();
        blockNames.forEach((biome, blockName) -> styles.put(biome, new ColumnStyle(blockState(biome, blockName), holder(holders, biome).is(BiomeTags.IS_OCEAN))));
        return new PlaceholderPalette(styles);
    }

    ColumnStyle style(BiomeId biome) {
        ColumnStyle style = styles.get(biome);
        if (style == null) {
            throw new IllegalStateException("no placeholder block for " + biome + ", which is not in the world map");
        }
        return style;
    }

    private static Holder<Biome> holder(Map<BiomeId, Holder<Biome>> holders, BiomeId biome) {
        Holder<Biome> holder = holders.get(biome);
        if (holder == null) {
            throw new IllegalStateException("the placeholder palette has a block for " + biome + ", which has no registered biome");
        }
        return holder;
    }

    private static BlockState blockState(BiomeId biome, String blockName) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(blockName))
            .orElseThrow(() -> new IllegalStateException("no block " + blockName + " for " + biome + " in the placeholder palette"))
            .defaultBlockState();
    }
}
