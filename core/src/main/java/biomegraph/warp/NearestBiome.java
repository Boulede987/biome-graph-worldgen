package biomegraph.warp;

import java.util.Optional;

import biomegraph.graph.BiomeId;
import biomegraph.hex.BlockColumn;

/** The centre of the world map's quart of a biome nearest to a block column, searched over the whole raster. */
public final class NearestBiome {

    private NearestBiome() {
    }

    public static Optional<BlockColumn> of(WorldMap map, BiomeId biome, int blockX, int blockZ) {
        Search search = new Search(map, biome, blockX, blockZ);
        for (int row = 0; row < map.raster().depthQuarts(); row++) {
            search.row(row);
        }
        return Optional.ofNullable(search.nearest);
    }

    private static final class Search {

        private final WorldMap map;
        private final BiomeId biome;
        private final int blockX;
        private final int blockZ;
        private BlockColumn nearest;
        private double nearestDistance = Double.POSITIVE_INFINITY;

        Search(WorldMap map, BiomeId biome, int blockX, int blockZ) {
            this.map = map;
            this.biome = biome;
            this.blockX = blockX;
            this.blockZ = blockZ;
        }

        void row(int row) {
            for (int column = 0; column < map.raster().widthQuarts(); column++) {
                quart(column, row);
            }
        }

        private void quart(int column, int row) {
            CellRaster raster = map.raster();
            if (!map.layout().biomeByCell().get(raster.cellOfQuart(column, row)).equals(biome)) {
                return;
            }
            BlockColumn centre = new BlockColumn(CellRaster.quartCentre(raster.minQuartX() + column), CellRaster.quartCentre(raster.minQuartZ() + row));
            double distance = Math.hypot(centre.blockX() - blockX, centre.blockZ() - blockZ);
            if (distance < nearestDistance) {
                nearest = centre;
                nearestDistance = distance;
            }
        }
    }
}
