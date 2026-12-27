package biomegraph.mod;

import java.util.Collection;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import biomegraph.graph.BiomeId;
import biomegraph.hex.BlockColumn;
import biomegraph.hex.HexBlockMapping;
import biomegraph.graph.ReliefId;
import biomegraph.warp.ReliefWeights;
import biomegraph.warp.WorldMap;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The running server's world map, made or read on first demand, while the server creates its levels.
 * Not at server start: the client draws nothing until then, so a long generation froze its window and
 * a failure hung it.
 */
final class ActiveWorld {

    private static final Object LIFECYCLE = new Object();
    private static MinecraftServer pendingServer;
    private static volatile ActiveWorld current;

    private final WorldMap worldMap;
    /** Name order: vanilla orders features by the biome list, so a per-run map order would vary the world between runs. */
    private final SortedMap<BiomeId, Holder<Biome>> holders;
    private final ReliefWeights reliefWeights;
    private final BlockColumn spawnColumn;

    ActiveWorld(WorldMap worldMap, Map<BiomeId, Holder<Biome>> holders, ReliefWeights reliefWeights) {
        this.worldMap = worldMap;
        this.holders = new TreeMap<>(holders);
        this.reliefWeights = reliefWeights;
        this.spawnColumn = HexBlockMapping.standard(worldMap.layout().radius()).centreOf(worldMap.spawnCell());
    }

    static void onServerAboutToStart(ServerAboutToStartEvent event) {
        synchronized (LIFECYCLE) {
            current = null;
            pendingServer = WorldStart.usesThisMod(event.getServer()) ? event.getServer() : null;
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        synchronized (LIFECYCLE) {
            current = null;
            pendingServer = null;
        }
    }

    static ActiveWorld current() {
        ActiveWorld world = current;
        return world != null ? world : prepareOnce();
    }

    /** Read while vanilla wires the noise settings, before the world map exists. */
    static SortedMap<ReliefId, ReliefFunction> registeredReliefs() {
        synchronized (LIFECYCLE) {
            if (pendingServer == null) {
                throw new IllegalStateException("the relief blend was wired outside a running server whose overworld uses this mod");
            }
            return RegisteredReliefs.of(pendingServer.registryAccess());
        }
    }

    /** Under the lifecycle lock, so a stopping server's map can never become the next server's. */
    private static ActiveWorld prepareOnce() {
        synchronized (LIFECYCLE) {
            if (current == null) {
                if (pendingServer == null) {
                    throw new IllegalStateException("the world map was asked for outside a running server whose overworld uses this mod");
                }
                current = WorldStart.prepare(pendingServer);
            }
            return current;
        }
    }

    Holder<Biome> biomeHolderAtBlock(int blockX, int blockZ) {
        BiomeId biome = worldMap.biomeAtBlock(blockX, blockZ);
        Holder<Biome> holder = holders.get(biome);
        if (holder == null) {
            throw new IllegalStateException("block " + blockX + ", " + blockZ + " reads " + biome + ", which has no registered biome");
        }
        return holder;
    }

    WorldMap worldMap() {
        return worldMap;
    }

    ReliefWeights reliefWeights() {
        return reliefWeights;
    }

    Collection<Holder<Biome>> biomeHolders() {
        return holders.values();
    }

    BlockColumn spawnColumn() {
        return spawnColumn;
    }
}
