package biomegraph.mod;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import biomegraph.builder.GeneratedWorld;
import biomegraph.builder.VarietySettings;
import biomegraph.builder.WorldGenerator;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.io.FingerprintFile;
import biomegraph.io.GraphBundle;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.SpawnHex;
import biomegraph.layout.UsableLibraryWorlds;
import biomegraph.terrain.PlaceholderBlocks;
import biomegraph.tier1.HexGraph;
import biomegraph.warp.BentWorld;
import biomegraph.warp.WarpSettings;
import biomegraph.warp.WorldBender;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelResource;

/** Makes the server world's hex map from the player seed: reads the graph pack, checks the world's fingerprint, runs the generator. */
final class WorldStart {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double NANOS_PER_SECOND = 1e9;

    private WorldStart() {
    }

    /** Empty when the overworld uses another generator: such a world needs no graph and gets no fingerprint. */
    static Optional<ActiveWorld> prepare(MinecraftServer server) {
        if (!usesThisMod(server)) {
            return Optional.empty();
        }
        GraphBundle bundle = GraphResources.load(server.getResourceManager());
        checkFingerprint(server, bundle.fingerprint());
        HexGraph graph = HexGraph.of(bundle.graph());
        Map<BiomeId, Holder<Biome>> holders = resolveBiomes(server, bundle);
        requireLandSpawnBiomes(bundle, holders);
        UsableLibraryWorlds usable = UsableLibraryWorlds.of(graph, bundle.libraryWorlds());
        usable.rejected().forEach(rejected -> LOGGER.warn("[biomegraphworldgen] library world {} breaks the graph and is not used; repair it with the editor check",
            rejected));
        long seed = server.getWorldData().worldGenOptions().seed();
        GeneratedWorld generated = generate(seed, graph, usable);
        BentWorld bent = bend(seed, graph, generated);
        PlaceholderPalette palette = PlaceholderPalette.of(PlaceholderBlocks.of(bundle.graph()), holders);
        return Optional.of(new ActiveWorld(generated.layout(), bent.map(), holders, palette, SpawnHex.of(graph, generated.layout())));
    }

    private static boolean usesThisMod(MinecraftServer server) {
        LevelStem overworld = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        return overworld != null && overworld.generator() instanceof PlaceholderChunkGenerator;
    }

    private static void checkFingerprint(MinecraftServer server, String fingerprint) {
        try {
            FingerprintFile.checkOrWrite(server.getWorldPath(LevelResource.ROOT), fingerprint);
        } catch (IOException unreadable) {
            throw new UncheckedIOException("could not check the world's biome graph fingerprint", unreadable);
        }
    }

    /** Every graph biome must be registered by a loaded mod or datapack; checked here, not later on a chunk thread. */
    private static Map<BiomeId, Holder<Biome>> resolveBiomes(MinecraftServer server, GraphBundle bundle) {
        Registry<Biome> registry = server.registryAccess().registryOrThrow(Registries.BIOME);
        Map<BiomeId, Holder<Biome>> holders = new HashMap<>();
        for (BiomeNode biome : bundle.graph().biomes()) {
            holders.put(biome.id(), holder(registry, biome.id()));
        }
        return holders;
    }

    private static Holder<Biome> holder(Registry<Biome> registry, BiomeId id) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path()));
        return registry.getHolder(key).orElseThrow(() -> new IllegalStateException("the biome graph names " + id + ", which no loaded mod or datapack registers"));
    }

    /** An ocean spawn would put the player under water. */
    private static void requireLandSpawnBiomes(GraphBundle bundle, Map<BiomeId, Holder<Biome>> holders) {
        for (BiomeId spawn : bundle.graph().spawnBiomes()) {
            if (holders.get(spawn).is(BiomeTags.IS_OCEAN)) {
                throw new IllegalStateException("spawn biome " + spawn + " is an ocean; the player would spawn under water. Remove its \"spawn\": true");
            }
        }
    }

    private static GeneratedWorld generate(long seed, HexGraph graph, UsableLibraryWorlds usable) {
        long start = System.nanoTime();
        GeneratedWorld generated = new WorldGenerator(VarietySettings.WORLD_CREATION).generate(graph, usable.usable(), seed);
        LOGGER.info("[biomegraphworldgen] seed {}: world {} from library world {}, {} steps kept, {} dropped, in {} s", seed,
            LayoutHash.of(generated.layout()), generated.startIndex(), generated.keptSteps(), generated.droppedSteps(),
            secondsSince(start));
        return generated;
    }

    /** All cores: the player waits for the world, and the bend checks every quart of the map. */
    private static BentWorld bend(long seed, HexGraph graph, GeneratedWorld generated) {
        long start = System.nanoTime();
        BentWorld bent = WorldBender.bend(graph, generated.layout(), seed, WarpSettings.WORLD, Runtime.getRuntime().availableProcessors());
        bent.strongerScalesRejected().forEach(rejected -> LOGGER.warn("[biomegraphworldgen] seed {}: border shaping fell back past {}", seed, rejected));
        LOGGER.info("[biomegraphworldgen] seed {}: borders bent and jittered at scale {}, raster {}, in {} s", seed, bent.scale(), bent.map().raster().fingerprint(),
            secondsSince(start));
        return bent;
    }

    private static String secondsSince(long startNanos) {
        return String.format(Locale.ROOT, "%.1f", (System.nanoTime() - startNanos) / NANOS_PER_SECOND);
    }
}
