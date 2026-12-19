package biomegraph.layout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/** Test helper: radius-1 worlds drawn by hand, a centre and its ring of six. */
final class SmallWorlds {

    static final BiomeId FIRST = new BiomeId("test", "first");
    static final BiomeId SECOND = new BiomeId("test", "second");
    static final BiomeId THIRD = new BiomeId("test", "third");
    static final int RADIUS = 1;
    static final HexLattice LATTICE = HexLattice.of(RADIUS);
    /** The ring in walking order, as (column, row). */
    static final int[][] RING = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};

    private SmallWorlds() {
    }

    /** A world with this centre and these six ring biomes, in {@link #RING} order. */
    static WorldLayout of(BiomeId centre, BiomeId... ring) {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), centre));
        for (int index = 0; index < RING.length; index++) {
            biomes.set(LATTICE.cellAt(RING[index][0], RING[index][1]), ring[index]);
        }
        return new WorldLayout(RADIUS, biomes);
    }

    static BiomeId[] ringOf(BiomeId biome) {
        BiomeId[] ring = new BiomeId[RING.length];
        Arrays.fill(ring, biome);
        return ring;
    }

    static int ringCell(int index) {
        return LATTICE.cellAt(RING[index][0], RING[index][1]);
    }
}
