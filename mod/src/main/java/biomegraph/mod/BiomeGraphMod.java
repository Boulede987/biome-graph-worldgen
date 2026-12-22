package biomegraph.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the biome source and chunk generator named in the mod's overworld dimension, and the world's lifecycle listeners. */
@Mod(BiomeGraphMod.MOD_ID)
public final class BiomeGraphMod {

    public static final String MOD_ID = "biomegraphworldgen";
    private static final String BIOME_SOURCE_NAME = "graph";
    private static final String CHUNK_GENERATOR_NAME = "placeholder";

    public BiomeGraphMod(IEventBus modEventBus) {
        modEventBus.addListener(BiomeGraphMod::registerWorldgenTypes);
        modEventBus.addListener(GraphFolderPack::addPackFinder);
        NeoForge.EVENT_BUS.addListener(ActiveWorld::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(ActiveWorld::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SpawnPlacer::onCreateSpawnPosition);
    }

    private static void registerWorldgenTypes(RegisterEvent event) {
        event.register(Registries.BIOME_SOURCE, helper -> helper.register(id(BIOME_SOURCE_NAME), GraphBiomeSource.CODEC));
        event.register(Registries.CHUNK_GENERATOR, helper -> helper.register(id(CHUNK_GENERATOR_NAME), PlaceholderChunkGenerator.CODEC));
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
