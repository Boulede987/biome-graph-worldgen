package biomegraph.mod;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import biomegraph.graph.BiomeId;
import biomegraph.graph.ReliefId;
import biomegraph.hex.BlockColumn;
import biomegraph.warp.NearestBiome;
import biomegraph.warp.ReliefWeights;
import biomegraph.warp.WorldMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /biomegraph heightmap at <x> <z> <radius>} and {@code /biomegraph heightmap biome <biome> <radius>}:
 * renders the overworld's surface heights around a point, or around the nearest quart of a biome, to a
 * PNG in the player world's {@code biomegraph/heightmaps} folder.
 */
final class HeightmapCommand {

    private static final int OPERATOR_LEVEL = 2;
    private static final int MIN_RADIUS = 16;
    private static final int MAX_RADIUS = 4096;
    /** Wider radii are sampled every few blocks, keeping the image near this many pixels across. */
    private static final int TARGET_PIXELS = 768;
    private static final String FOLDER = "biomegraph/heightmaps";
    private static final double NANOS_PER_SECOND = 1e9;
    private static final SimpleCommandExceptionType NOT_THIS_MOD = new SimpleCommandExceptionType(Component.literal("this world's overworld does not use the biome graph"));

    private HeightmapCommand() {
    }

    static void register(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("biomegraph").requires(source -> source.hasPermission(OPERATOR_LEVEL))
            .then(Commands.literal("heightmap")
                .then(Commands.literal("at")
                    .then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer())
                            .then(Commands.argument("radius", IntegerArgumentType.integer(MIN_RADIUS, MAX_RADIUS))
                                .executes(HeightmapCommand::renderAt)))))
                .then(Commands.literal("biome")
                    .then(Commands.argument("biome", ResourceLocationArgument.id())
                        .then(Commands.argument("radius", IntegerArgumentType.integer(MIN_RADIUS, MAX_RADIUS))
                            .executes(HeightmapCommand::renderNearBiome))))));
    }

    private static int renderAt(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return render(context.getSource(), new BlockColumn(IntegerArgumentType.getInteger(context, "x"), IntegerArgumentType.getInteger(context, "z")),
            IntegerArgumentType.getInteger(context, "radius"));
    }

    private static int renderNearBiome(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "biome");
        BiomeId biome = new BiomeId(id.getNamespace(), id.getPath());
        Vec3 from = context.getSource().getPosition();
        Optional<BlockColumn> centre = NearestBiome.of(activeWorld(context.getSource()).worldMap(), biome, (int) Math.floor(from.x), (int) Math.floor(from.z));
        if (centre.isEmpty()) {
            context.getSource().sendFailure(Component.literal("the world map has no " + biome));
            return 0;
        }
        return render(context.getSource(), centre.get(), IntegerArgumentType.getInteger(context, "radius"));
    }

    private static int render(CommandSourceStack source, BlockColumn centre, int radius) throws CommandSyntaxException {
        ActiveWorld world = activeWorld(source);
        ServerLevel level = source.getServer().getLevel(Level.OVERWORLD);
        int span = 2 * radius;
        int step = Math.max(1, Math.ceilDiv(span, TARGET_PIXELS));
        int size = span / step;
        int minBlockX = centre.blockX() - radius;
        int minBlockZ = centre.blockZ() - radius;
        long started = System.nanoTime();
        int[] heights = SurfaceHeights.of(level, minBlockX, minBlockZ, size, step);
        int[] reliefs = reliefIndices(world.worldMap(), world.reliefWeights(), minBlockX, minBlockZ, size, step);
        Path file = source.getServer().getWorldPath(LevelResource.ROOT).resolve(FOLDER)
            .resolve("heightmap_" + centre.blockX() + "_" + centre.blockZ() + "_r" + radius + ".png").toAbsolutePath().normalize();
        try {
            HeightImage.write(file, heights, reliefs, size, step);
        } catch (IOException failed) {
            throw new IllegalStateException("could not write the height map around " + centre.blockX() + ", " + centre.blockZ()
                + " (radius " + radius + ", " + size + " pixels across, " + step + " blocks per pixel) to " + file, failed);
        }
        double seconds = (System.nanoTime() - started) / NANOS_PER_SECOND;
        String highest = highestByRelief(heights, reliefs, world.reliefWeights().order());
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "height map around %d, %d (radius %d, %d blocks per pixel, %.1f s, highest surface %s): %s",
            centre.blockX(), centre.blockZ(), radius, step, seconds, highest, file)), false);
        return 1;
    }

    /** The highest surface y of each relief in the image, to tune a relief's height against another's. */
    private static String highestByRelief(int[] heights, int[] reliefs, List<ReliefId> order) {
        Map<ReliefId, Integer> highest = new TreeMap<>(Comparator.comparing(ReliefId::toString));
        for (int pixel = 0; pixel < heights.length; pixel++) {
            highest.merge(order.get(reliefs[pixel]), heights[pixel], Math::max);
        }
        return highest.toString();
    }

    private static int[] reliefIndices(WorldMap map, ReliefWeights weights, int minBlockX, int minBlockZ, int size, int step) {
        int[] reliefs = new int[size * size];
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                reliefs[row * size + column] = reliefIndex(map, weights, minBlockX + column * step, minBlockZ + row * step);
            }
        }
        return reliefs;
    }

    private static int reliefIndex(WorldMap map, ReliefWeights weights, int blockX, int blockZ) {
        ReliefId relief = map.reliefAtBlock(blockX, blockZ);
        int index = weights.order().indexOf(relief);
        if (index < 0) {
            throw new IllegalStateException("the world map gives block " + blockX + ", " + blockZ + " relief " + relief + ", which is not among the weighed reliefs " + weights.order());
        }
        return index;
    }

    private static ActiveWorld activeWorld(CommandSourceStack source) throws CommandSyntaxException {
        if (!WorldStart.usesThisMod(source.getServer())) {
            throw NOT_THIS_MOD.create();
        }
        return ActiveWorld.current();
    }
}
