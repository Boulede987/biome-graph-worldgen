package biomegraph.mod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Turns {@code <game folder>/biomegraph/} into a datapack on for every world, so a mod user or a
 * modpack supplies its own graph and library worlds without a jar per graph. A world's own datapack
 * placed above it still overrides it.
 */
final class GraphFolderPack {

    static final String FOLDER = "biomegraph";
    private static final String PACK_ID = BiomeGraphMod.MOD_ID + "/game_folder";
    private static final String METADATA = "pack.mcmeta";

    private GraphFolderPack() {
    }

    static void addPackFinder(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        Path folder = FMLPaths.GAMEDIR.get().resolve(FOLDER);
        if (!Files.isDirectory(folder)) {
            return;
        }
        if (!Files.isRegularFile(folder.resolve(METADATA))) {
            throw new IllegalStateException(folder + " holds no " + METADATA + "; the biome graph folder is read as a datapack and needs one");
        }
        PackLocationInfo location = new PackLocationInfo(PACK_ID, Component.literal("Biome graph (game folder)"), PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(location, new PathPackResources.PathResourcesSupplier(folder), PackType.SERVER_DATA,
            new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
        if (pack == null) {
            throw new IllegalStateException(folder.resolve(METADATA) + " could not be read as datapack metadata");
        }
        event.addRepositorySource(packs -> packs.accept(pack));
    }
}
