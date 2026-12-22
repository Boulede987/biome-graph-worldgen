package biomegraph.terrain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;

/** The placeholder block of each graph biome, by Minecraft block id: a different block per biome, in graph order. */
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

    public static Map<BiomeId, String> of(BiomeGraph graph) {
        int biomeCount = graph.biomes().size();
        if (biomeCount > ALL.size()) {
            throw new IllegalArgumentException("the graph has " + biomeCount + " biomes, the placeholder palette only " + ALL.size() + " distinct blocks");
        }
        Map<BiomeId, String> blocks = new HashMap<>();
        for (int index = 0; index < biomeCount; index++) {
            blocks.put(graph.biomes().get(index).id(), ALL.get(index));
        }
        return Map.copyOf(blocks);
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
