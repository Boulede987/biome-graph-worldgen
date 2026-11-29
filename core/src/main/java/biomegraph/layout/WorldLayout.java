package biomegraph.layout;

import java.util.List;

import biomegraph.graph.BiomeId;

/** The biome of every cell of a radius-R hexagon, in {@link biomegraph.hex.HexLattice} order. */
public record WorldLayout(int radius, List<BiomeId> biomeByCell) {

    public WorldLayout {
        biomeByCell = List.copyOf(biomeByCell);
    }
}
