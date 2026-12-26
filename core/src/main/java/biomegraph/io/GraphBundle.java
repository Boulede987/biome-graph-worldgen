package biomegraph.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import biomegraph.graph.BiomeGraph;
import biomegraph.layout.WorldLayout;

/**
 * A graph with its library worlds, as a game reads them from its datapacks. Library worlds are put in
 * name order: the generator picks its start world by index, so the same seed needs the same order on
 * every machine.
 */
public record GraphBundle(BiomeGraph graph, SortedMap<String, WorldLayout> libraryWorlds, String fingerprint) {

    public GraphBundle {
        libraryWorlds = new TreeMap<>(libraryWorlds);
    }

    /** {@code worldTextsByName}: each library world's text by the name that orders it and names it in errors. */
    public static GraphBundle fromTexts(String graphText, Map<String, String> worldTextsByName) {
        SortedMap<String, String> ordered = new TreeMap<>(worldTextsByName);
        SortedMap<String, WorldLayout> worlds = new TreeMap<>();
        ordered.forEach((name, text) -> worlds.put(name, LayoutFile.read(text, name)));
        return new GraphBundle(GraphReader.read(graphText), worlds, GraphFingerprint.of(graphText, new ArrayList<>(ordered.values())));
    }

    public List<WorldLayout> libraryWorldList() {
        return List.copyOf(libraryWorlds.values());
    }
}
