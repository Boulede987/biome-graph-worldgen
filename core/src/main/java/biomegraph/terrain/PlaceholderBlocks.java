package biomegraph.terrain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import biomegraph.graph.BiomeId;

/** The placeholder block of each biome, by Minecraft block id: a different block per biome, in the order given. */
public final class PlaceholderBlocks {

    private static final List<String> DYE_COLOURS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    /** Dyed families first: their colours read best on a map. */
    private static final List<String> DYED_FAMILIES = List.of("concrete", "terracotta", "wool", "glazed_terracotta");
    private static final List<String> EXTRA_BLOCKS = List.of("terracotta", "iron_block", "gold_block", "diamond_block", "emerald_block",
        "lapis_block", "redstone_block", "coal_block", "copper_block", "amethyst_block", "prismarine", "quartz_block", "hay_block",
        "moss_block", "purpur_block", "bone_block");
    private static final String NAMESPACE = "minecraft:";
    static final List<String> ALL = allBlocks();

    private PlaceholderBlocks() {
    }

    public static Map<BiomeId, String> of(List<BiomeId> biomes) {
        if (biomes.size() > ALL.size()) {
            throw new IllegalArgumentException("the world map uses " + biomes.size() + " biomes, the placeholder palette only " + ALL.size() + " distinct blocks");
        }
        Map<BiomeId, String> blocks = new HashMap<>();
        for (int index = 0; index < biomes.size(); index++) {
            assignBlock(blocks, biomes.get(index), ALL.get(index));
        }
        return Map.copyOf(blocks);
    }

    private static void assignBlock(Map<BiomeId, String> blocks, BiomeId biome, String block) {
        if (blocks.putIfAbsent(biome, block) != null) {
            throw new IllegalArgumentException(biome + " is listed twice; each biome gets one placeholder block");
        }
    }

    private static List<String> allBlocks() {
        List<String> blocks = new ArrayList<>();
        DYED_FAMILIES.forEach(family -> blocks.addAll(dyed(family)));
        EXTRA_BLOCKS.forEach(block -> blocks.add(NAMESPACE + block));
        return List.copyOf(blocks);
    }

    private static List<String> dyed(String family) {
        return DYE_COLOURS.stream().map(colour -> NAMESPACE + colour + "_" + family).toList();
    }
}
