package biomegraph.mod;

import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import biomegraph.builder.GeneratedWorld;
import biomegraph.builder.VarietySettings;
import biomegraph.builder.WorldGenerator;
import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.ReliefId;
import biomegraph.graph.BiomeGraph;
import biomegraph.io.GraphBundle;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.ReliefPick;
import biomegraph.layout.SpawnHex;
import biomegraph.layout.UsableLibraryWorlds;
import biomegraph.tier1.HexGraph;
import biomegraph.warp.BentWorld;
import biomegraph.warp.WarpSettings;
import biomegraph.warp.WorldBender;
import biomegraph.warp.ReliefBlending;
import biomegraph.warp.ReliefWeights;
import biomegraph.warp.WorldMap;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.storage.LevelResource;

/** The player world's overworld map: read when stored, else made from the seed and the graph pack and stored. Each stage is logged with its time. */
final class WorldStart {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String LOG_PREFIX = "[biomegraphworldgen] ";
    private static final double NANOS_PER_SECOND = 1e9;

    private WorldStart() {
    }

    /**
     * Whether the overworld uses this mod's generator. Throws when it does but another pack replaced the
     * overworld noise settings: the reliefs would be silently skipped for that pack's terrain.
     */
    static boolean usesThisMod(MinecraftServer server) {
        LevelStem overworld = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(LevelStem.OVERWORLD);
        if (overworld == null || !(overworld.generator() instanceof ReliefChunkGenerator generator)) {
            return false;
        }
        DensityFunction density = unwrapped(generator.generatorSettings().value().noiseRouter().finalDensity());
        if (!(density instanceof ReliefBlend)) {
            throw new IllegalStateException("the overworld noise settings " + generator.generatorSettings().unwrapKey().map(Object::toString).orElse("(inline)")
                + " do not blend this mod's reliefs; another datapack or mod replaced them (Terralith and Tectonic do), and this mod does not support that."
                + " Final density: " + density);
        }
        return true;
    }

    static ActiveWorld prepare(MinecraftServer server) {
        Path file = WorldMapStore.fileOf(server.getWorldPath(LevelResource.ROOT), Level.OVERWORLD);
        Optional<WorldMap> stored = timed("reading the stored world map", () -> WorldMapStore.read(file));
        if (stored.isPresent()) {
            return activeWorld(server, logged("world map read from " + file.toAbsolutePath().normalize(), stored.get()));
        }
        return created(server, file);
    }

    /** The router codec wraps even an inline density in a holder; the noise settings wrap the blend in an interpolated marker. */
    private static DensityFunction unwrapped(DensityFunction density) {
        if (density instanceof DensityFunctions.HolderHolder holder) {
            return unwrapped(holder.function().value());
        }
        return density instanceof DensityFunctions.MarkerOrMarked marked ? unwrapped(marked.wrapped()) : density;
    }

    private static ActiveWorld activeWorld(MinecraftServer server, WorldMap map) {
        Map<BiomeId, Holder<Biome>> holders = resolveBiomes(server, map.biomes());
        SortedMap<ReliefId, ReliefFunction> registered = RegisteredReliefs.of(server.registryAccess());
        map.reliefs().forEach(relief -> requireRegistered(registered, relief, "the world map"));
        Map<ReliefId, ReliefBlending> blending = new TreeMap<>();
        registered.forEach((relief, function) -> blending.put(relief, blendingOf(relief, function)));
        return new ActiveWorld(map, holders, new ReliefWeights(map, List.copyOf(registered.keySet()), blending));
    }

    private static ReliefBlending blendingOf(ReliefId relief, ReliefFunction function) {
        try {
            return new ReliefBlending(function.blendBlocks(), function.riseBlocks(), function.baseHeight(), function.heightScale());
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("relief " + relief + ": " + invalid.getMessage(), invalid);
        }
    }

    /** The active world is built before the map is stored: a map the mod cannot use must not be kept in the player world. */
    private static ActiveWorld created(MinecraftServer server, Path file) {
        long seed = server.getWorldData().worldGenOptions().seed();
        GraphBundle bundle = timed("reading the biome graph", () -> GraphResources.load(server.getResourceManager()));
        HexGraph graph = HexGraph.of(bundle.graph());
        requireLandSpawnBiomes(bundle, resolveBiomes(server, bundle.graph().biomes().stream().map(BiomeNode::id).toList()));
        requireReliefs(bundle.graph(), RegisteredReliefs.of(server.registryAccess()));
        UsableLibraryWorlds usable = UsableLibraryWorlds.of(graph, bundle.libraryWorlds());
        usable.rejected().forEach(WorldStart::logRejected);
        GeneratedWorld generated = timed("generating the layout", () -> generate(seed, graph, usable));
        BentWorld bent = timed("shaping the borders", () -> bend(seed, graph, generated));
        List<ReliefId> reliefs = ReliefPick.of(bundle.graph(), generated.layout(), seed);
        WorldMap map = new WorldMap(generated.layout(), bent.raster(), reliefs, SpawnHex.of(graph, generated.layout()));
        ActiveWorld active = activeWorld(server, map);
        timedStep("storing the world map", () -> WorldMapStore.write(file, map));
        logged("world map stored in " + file.toAbsolutePath().normalize(), map);
        return active;
    }

    /** Every graph biome needs a relief the datapacks define; checked before the 40 s of generation. */
    private static void requireReliefs(BiomeGraph graph, SortedMap<ReliefId, ReliefFunction> registered) {
        for (BiomeNode biome : graph.biomes()) {
            requireBiomeReliefs(graph, biome.id(), registered);
        }
    }

    private static void requireBiomeReliefs(BiomeGraph graph, BiomeId biome, SortedMap<ReliefId, ReliefFunction> registered) {
        List<ReliefId> reliefs = graph.reliefsOf(biome);
        if (reliefs.isEmpty()) {
            throw new IllegalStateException(biome + " has no relief; give it at least one \"reliefs\" entry in the graph");
        }
        reliefs.forEach(relief -> requireRegistered(registered, relief, biome.toString()));
    }

    private static void requireRegistered(SortedMap<ReliefId, ReliefFunction> registered, ReliefId relief, String user) {
        if (!registered.containsKey(relief)) {
            throw new IllegalStateException(user + " names relief " + relief + ", which no datapack defines as a density function of type biomegraphworldgen:relief;"
                + " defined: " + registered.keySet());
        }
    }

    private static void logRejected(String rejected) {
        LOGGER.warn(LOG_PREFIX + "library world {} breaks the graph and is not used; repair it with the editor check", rejected);
    }

    /** Every biome must be registered by a loaded mod or datapack; checked here, not later on a chunk thread. */
    private static Map<BiomeId, Holder<Biome>> resolveBiomes(MinecraftServer server, Collection<BiomeId> biomes) {
        Registry<Biome> registry = server.registryAccess().registryOrThrow(Registries.BIOME);
        Map<BiomeId, Holder<Biome>> holders = new HashMap<>();
        for (BiomeId biome : biomes) {
            holders.put(biome, holder(registry, biome));
        }
        return holders;
    }

    private static Holder<Biome> holder(Registry<Biome> registry, BiomeId id) {
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(id.namespace(), id.path()));
        return registry.getHolder(key).orElseThrow(() -> new IllegalStateException("the world map or the biome graph names " + id
            + ", which no loaded mod or datapack registers; load the mod or datapack that adds it"));
    }

    /** An ocean spawn would put the player under water. */
    private static void requireLandSpawnBiomes(GraphBundle bundle, Map<BiomeId, Holder<Biome>> holders) {
        for (BiomeId spawn : bundle.graph().spawnBiomes()) {
            requireLandSpawn(spawn, holders);
        }
    }

    private static void requireLandSpawn(BiomeId spawn, Map<BiomeId, Holder<Biome>> holders) {
        if (holders.get(spawn).is(BiomeTags.IS_OCEAN)) {
            throw new IllegalStateException("spawn biome " + spawn + " is an ocean; the player would spawn under water. Remove its \"spawn\": true in the graph");
        }
    }

    private static GeneratedWorld generate(long seed, HexGraph graph, UsableLibraryWorlds usable) {
        GeneratedWorld generated = new WorldGenerator(VarietySettings.WORLD_CREATION).generate(graph, usable.usable(), seed);
        LOGGER.info(LOG_PREFIX + "seed {}: layout {} from library world {}, {} steps kept, {} dropped", seed, LayoutHash.of(generated.layout()),
            usable.usableNames().get(generated.startIndex()), generated.keptSteps(), generated.droppedSteps());
        return generated;
    }

    /** All cores: the player waits for the player world, and the bend checks every quart of the map. */
    private static BentWorld bend(long seed, HexGraph graph, GeneratedWorld generated) {
        BentWorld bent = WorldBender.bend(graph, generated.layout(), seed, WarpSettings.WORLD, Runtime.getRuntime().availableProcessors());
        bent.strongerScalesRejected().forEach(rejected -> LOGGER.warn(LOG_PREFIX + "seed {}: border shaping fell back past {}", seed, rejected));
        LOGGER.info(LOG_PREFIX + "seed {}: borders bent and jittered at scale {}, raster {}", seed, bent.scale(), bent.raster().fingerprint());
        return bent;
    }

    private static <T> T timed(String stage, Supplier<T> work) {
        LOGGER.info(LOG_PREFIX + "{}", stage);
        long start = System.nanoTime();
        T result = work.get();
        LOGGER.info(LOG_PREFIX + "{}: done in {} s", stage, String.format(Locale.ROOT, "%.1f", (System.nanoTime() - start) / NANOS_PER_SECOND));
        return result;
    }

    private static void timedStep(String stage, Runnable work) {
        timed(stage, () -> {
            work.run();
            return stage;
        });
    }

    private static WorldMap logged(String event, WorldMap map) {
        LOGGER.info(LOG_PREFIX + "{}: layout {}, raster {}", event, LayoutHash.of(map.layout()), map.raster().fingerprint());
        return map;
    }
}
