package biomegraph.io;

import java.nio.file.Path;
import java.util.List;

import biomegraph.layout.WorldLayout;

/** The library worlds found for a graph; it ships only if at least one is valid. */
public record LibraryWorldsReport(Path folder, List<LibraryWorld> worlds) {

    public LibraryWorldsReport {
        worlds = List.copyOf(worlds);
    }

    public boolean shippable() {
        return worlds.stream().anyMatch(LibraryWorld::valid);
    }

    /** Every library world, valid or not. */
    public List<WorldLayout> layouts() {
        return worlds.stream().map(LibraryWorld::layout).toList();
    }

    /** The library worlds the graph accepts, in file order. */
    public List<WorldLayout> validLayouts() {
        return worlds.stream().filter(LibraryWorld::valid).map(LibraryWorld::layout).toList();
    }

    public long validCount() {
        return worlds.stream().filter(LibraryWorld::valid).count();
    }
}
