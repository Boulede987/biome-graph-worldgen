package biomegraph.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the biome source, chunk generator and density function types the mod's datapack names, the world's lifecycle listeners and the height map command. */
@Mod(BiomeGraphMod.MOD_ID)
public final class BiomeGraphMod {

    public static final String MOD_ID = "biomegraphworldgen";
    private static final String BIOME_SOURCE_NAME = "graph";
    private static final String CHUNK_GENERATOR_NAME = "relief_noise";
    private static final String RELIEF_NAME = "relief";
    private static final String RELIEF_BLEND_NAME = "relief_blend";

    public BiomeGraphMod(IEventBus modEventBus) {
        modEventBus.addListener(BiomeGraphMod::registerWorldgenTypes);
        modEventBus.addListener(GraphFolderPack::addPackFinder);
        NeoForge.EVENT_BUS.addListener(ActiveWorld::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(ActiveWorld::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SpawnPlacer::onCreateSpawnPosition);
        NeoForge.EVENT_BUS.addListener(HeightmapCommand::register);
    }

    private static void registerWorldgenTypes(RegisterEvent event) {
        event.register(Registries.BIOME_SOURCE, helper -> helper.register(id(BIOME_SOURCE_NAME), GraphBiomeSource.CODEC));
        event.register(Registries.CHUNK_GENERATOR, helper -> helper.register(id(CHUNK_GENERATOR_NAME), ReliefChunkGenerator.CODEC));
        event.register(Registries.DENSITY_FUNCTION_TYPE, helper -> {
            helper.register(id(RELIEF_NAME), ReliefFunction.CODEC);
            helper.register(id(RELIEF_BLEND_NAME), ReliefBlend.CODEC);
        });
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
