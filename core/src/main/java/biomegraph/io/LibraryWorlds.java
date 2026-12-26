package biomegraph.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutValidator;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * The valid worlds that ship with a graph: the graph {@code <dir>/<name>.json} keeps them in
 * {@code <dir>/worlds/<name>/}, one {@link LayoutFile} per world. A graph ships only when at least
 * one of them is valid under it.
 */
public final class LibraryWorlds {

    private static final String WORLDS_FOLDER = "worlds";
    private static final String GRAPH_EXTENSION = ".json";
    private static final String WORLD_EXTENSION = ".txt";
    private static final String WORLD_PREFIX = "world-";
    /** Enough hash digits to tell library worlds apart in a folder. */
    private static final int NAME_HASH_DIGITS = 16;

    private LibraryWorlds() {
    }

    public static Path folderFor(Path graphFile) {
        String name = graphFile.getFileName().toString();
        if (!name.endsWith(GRAPH_EXTENSION)) {
            throw new IllegalArgumentException(graphFile + ": a graph file name ends in " + GRAPH_EXTENSION);
        }
        Path directory = graphFile.toAbsolutePath().normalize().getParent();
        return directory.resolve(WORLDS_FOLDER).resolve(name.substring(0, name.length() - GRAPH_EXTENSION.length()));
    }

    /** Every library world of the graph, in file name order, each with the rules it breaks; none when the folder is missing. */
    public static LibraryWorldsReport check(HexGraph graph, Path graphFile) throws IOException {
        Path folder = folderFor(graphFile);
        List<LibraryWorld> worlds = new ArrayList<>();
        for (Path file : worldFiles(folder)) {
            WorldLayout layout = LayoutFile.read(file);
            worlds.add(new LibraryWorld(file, layout, LayoutValidator.violations(graph, layout)));
        }
        return new LibraryWorldsReport(folder, worlds);
    }

    /** Writes the world into the graph's folder, named by its hash; returns the file. */
    public static Path save(WorldLayout layout, Path graphFile) throws IOException {
        Path folder = Files.createDirectories(folderFor(graphFile));
        Path file = folder.resolve(WORLD_PREFIX + LayoutHash.of(layout).substring(0, NAME_HASH_DIGITS) + WORLD_EXTENSION);
        LayoutFile.write(layout, file);
        return file;
    }

    /**
     * Saves a repaired world in place of the one library world it was repaired from; returns the new
     * file. The old one is deleted unless the repair kept the world unchanged. A repair equal to
     * another library world shares its file, leaving one world fewer.
     */
    public static Path replace(Path oldFile, WorldLayout repaired, Path graphFile) throws IOException {
        Path folder = folderFor(graphFile);
        Path old = oldFile.toAbsolutePath().normalize();
        if (!folder.equals(old.getParent())) {
            throw new IllegalArgumentException(oldFile + " is not a library world of " + graphFile + "; its worlds are in " + folder);
        }
        Path saved = save(repaired, graphFile);
        if (!saved.equals(old)) {
            Files.delete(old);
        }
        return saved;
    }

    private static List<Path> worldFiles(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().endsWith(WORLD_EXTENSION)).sorted().toList();
        }
    }
}
