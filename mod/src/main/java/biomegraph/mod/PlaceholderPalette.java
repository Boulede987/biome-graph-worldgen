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

/** Each graph biome's placeholder block, and whether it is an ocean (water above its floor). */
final class PlaceholderPalette {

    record ColumnStyle(BlockState surface, boolean ocean) {
    }

    private final Map<BiomeId, ColumnStyle> styles;

    private PlaceholderPalette(Map<BiomeId, ColumnStyle> styles) {
        this.styles = Map.copyOf(styles);
    }

    /** {@code blockNames}: each biome's block id, as {@link biomegraph.terrain.PlaceholderBlocks} assigns them. */
    static PlaceholderPalette of(Map<BiomeId, String> blockNames, Map<BiomeId, Holder<Biome>> holders) {
        Map<BiomeId, ColumnStyle> styles = new HashMap<>();
        blockNames.forEach((biome, blockName) -> styles.put(biome, new ColumnStyle(blockState(blockName), holders.get(biome).is(BiomeTags.IS_OCEAN))));
        return new PlaceholderPalette(styles);
    }

    ColumnStyle style(BiomeId biome) {
        ColumnStyle style = styles.get(biome);
        if (style == null) {
            throw new IllegalStateException("no placeholder block for " + biome + ", which is not in the graph");
        }
        return style;
    }

    private static BlockState blockState(String blockName) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(blockName))
            .orElseThrow(() -> new IllegalStateException("no block " + blockName + " for the placeholder palette"))
            .defaultBlockState();
    }
}
