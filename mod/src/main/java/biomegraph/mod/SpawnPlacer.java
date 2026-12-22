package biomegraph.mod;

import biomegraph.hex.BlockColumn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.level.LevelEvent;

/** A new world's spawn: on the ground at the centre of the spawn hex, instead of vanilla's search. */
final class SpawnPlacer {

    private static final float FACING_ANGLE = 0;

    private SpawnPlacer() {
    }

    static void onCreateSpawnPosition(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Level.OVERWORLD.equals(level.dimension())
            || !(level.getChunkSource().getGenerator() instanceof PlaceholderChunkGenerator generator)) {
            return;
        }
        BlockColumn column = ActiveWorld.current().spawnColumn();
        int groundY = generator.getBaseHeight(column.blockX(), column.blockZ(), Heightmap.Types.MOTION_BLOCKING, level, level.getChunkSource().randomState());
        level.setDefaultSpawnPos(new BlockPos(column.blockX(), groundY, column.blockZ()), FACING_ANGLE);
        event.setCanceled(true);
    }
}
