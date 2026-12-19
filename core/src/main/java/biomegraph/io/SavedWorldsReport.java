package biomegraph.io;

import java.nio.file.Path;
import java.util.List;

import biomegraph.layout.WorldLayout;

/** The saved worlds found for a graph; it ships only if at least one is valid. */
public record SavedWorldsReport(Path folder, List<SavedWorld> worlds) {

    public SavedWorldsReport {
        worlds = List.copyOf(worlds);
    }

    public boolean shippable() {
        return worlds.stream().anyMatch(SavedWorld::valid);
    }

    /** Every saved world, valid or not. */
    public List<WorldLayout> layouts() {
        return worlds.stream().map(SavedWorld::layout).toList();
    }

    /** The saved worlds the graph accepts, in file order. */
    public List<WorldLayout> validLayouts() {
        return worlds.stream().filter(SavedWorld::valid).map(SavedWorld::layout).toList();
    }

    public long validCount() {
        return worlds.stream().filter(SavedWorld::valid).count();
    }
}
