package biomegraph.mod;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import biomegraph.io.WorldMapFile;
import biomegraph.warp.WorldMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Where a player world keeps each dimension's world map: {@code biomegraph/<namespace>/<dimension>.worldmap} in its folder. */
final class WorldMapStore {

    private static final String FOLDER = "biomegraph";
    private static final String EXTENSION = ".worldmap";

    private WorldMapStore() {
    }

    static Path fileOf(Path worldFolder, ResourceKey<Level> dimension) {
        return worldFolder.resolve(FOLDER).resolve(dimension.location().getNamespace()).resolve(dimension.location().getPath() + EXTENSION);
    }

    /** Empty when the player world has no map yet: it is being created. A file whose presence cannot be told is read, and fails loud. */
    static Optional<WorldMap> read(Path file) {
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(WorldMapFile.read(file));
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not read the world map " + file.toAbsolutePath().normalize(), unreadable);
        }
    }

    static void write(Path file, WorldMap map) {
        try {
            WorldMapFile.write(file, map);
        } catch (IOException unwritable) {
            throw new UncheckedIOException("could not store the world map " + file.toAbsolutePath().normalize(), unwritable);
        }
    }
}
