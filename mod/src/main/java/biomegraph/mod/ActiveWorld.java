package biomegraph.mod;

import java.util.Collection;
import java.util.Map;

import biomegraph.graph.BiomeId;
import biomegraph.hex.BlockColumn;
import biomegraph.hex.HexBlockMapping;
import biomegraph.layout.WorldLayout;
import biomegraph.warp.BentMap;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The hex map of the running server's world, made before any level exists: Minecraft reads the biome
 * source's biome list while creating the levels. Absent when the overworld does not use this mod.
 */
final class ActiveWorld {

    private static volatile ActiveWorld current;

    private final WorldLayout layout;
    private final BentMap bentMap;
    private final Map<BiomeId, Holder<Biome>> holders;
    private final PlaceholderPalette palette;
    private final BlockColumn spawnColumn;

    ActiveWorld(WorldLayout layout, BentMap bentMap, Map<BiomeId, Holder<Biome>> holders, PlaceholderPalette palette, int spawnCell) {
        this.layout = layout;
        this.bentMap = bentMap;
        this.holders = Map.copyOf(holders);
        this.palette = palette;
        this.spawnColumn = HexBlockMapping.standard(layout.radius()).centreOf(spawnCell);
    }

    static void onServerAboutToStart(ServerAboutToStartEvent event) {
        current = WorldStart.prepare(event.getServer()).orElse(null);
    }

    static void onServerStopped(ServerStoppedEvent event) {
        current = null;
    }

    static ActiveWorld current() {
        ActiveWorld world = current;
        if (world == null) {
            throw new IllegalStateException("the biome map was asked for before the server generated it, or after it stopped");
        }
        return world;
    }

    Holder<Biome> biomeHolderAtBlock(int blockX, int blockZ) {
        return holders.get(biomeAtBlock(blockX, blockZ));
    }

    PlaceholderPalette.ColumnStyle styleAtBlock(int blockX, int blockZ) {
        return palette.style(biomeAtBlock(blockX, blockZ));
    }

    int cellAtBlock(int blockX, int blockZ) {
        return bentMap.cellAtBlock(blockX, blockZ);
    }

    Collection<Holder<Biome>> biomeHolders() {
        return holders.values();
    }

    BlockColumn spawnColumn() {
        return spawnColumn;
    }

    private BiomeId biomeAtBlock(int blockX, int blockZ) {
        return layout.biomeByCell().get(cellAtBlock(blockX, blockZ));
    }
}
