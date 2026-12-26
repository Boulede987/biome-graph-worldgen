package biomegraph.mod;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import biomegraph.io.GraphBundle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Reads the graph and its library worlds from the world's datapacks. */
final class GraphResources {

    private static final ResourceLocation GRAPH = BiomeGraphMod.id("biomegraph/graph.json");
    private static final String WORLDS = "biomegraph/worlds";
    private static final String WORLD_EXTENSION = ".txt";

    private GraphResources() {
    }

    static GraphBundle load(ResourceManager resources) {
        Resource graphResource = resources.getResource(GRAPH).orElseThrow(() -> new IllegalStateException("no biome graph in the world's datapacks: put "
            + "graph.json at <game folder>/" + GraphFolderPack.FOLDER + "/data/" + GRAPH.getNamespace() + "/" + GRAPH.getPath() + " (with pack.mcmeta in <game folder>/"
            + GraphFolderPack.FOLDER + "), or at data/" + GRAPH.getNamespace() + "/" + GRAPH.getPath() + " in a world datapack"));
        Map<String, String> worldTexts = new HashMap<>();
        resources.listResources(WORLDS, location -> location.getPath().endsWith(WORLD_EXTENSION))
            .forEach((location, resource) -> worldTexts.put(location.toString(), text(location, resource)));
        return GraphBundle.fromTexts(text(GRAPH, graphResource), worldTexts);
    }

    private static String text(ResourceLocation location, Resource resource) {
        try (InputStream input = resource.open()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not read " + location + " from pack " + resource.sourcePackId(), unreadable);
        }
    }
}
