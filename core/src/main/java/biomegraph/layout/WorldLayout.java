package biomegraph.layout;

import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/** The biome of every cell of a radius-R hexagon, in {@link biomegraph.hex.HexLattice} order. */
public record WorldLayout(int radius, List<BiomeId> biomeByCell) {

    public WorldLayout {
        if (biomeByCell.size() != HexLattice.cellCount(radius)) {
            throw new IllegalArgumentException("a world of radius " + radius + " has " + HexLattice.cellCount(radius) + " hexes, got "
                + biomeByCell.size() + " biomes");
        }
        biomeByCell = List.copyOf(biomeByCell);
    }
}
