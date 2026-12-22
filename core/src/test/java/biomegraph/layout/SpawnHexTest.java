package biomegraph.layout;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class SpawnHexTest {

    private static final int RADIUS = 2;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final int ONE_HEX_BLOCKS = 100;
    private static final int MAX_BLOCKS = 500;
    private static final HexGraph LAND_SPAWNS = HexGraph.of(graph().spawn(LAND).graph());

    @Test
    void aSpawnBiomeAtTheCentreIsChosen() {
        WorldLayout world = world(LAND, LATTICE.cellAt(0, 0), LATTICE.cellAt(2, 0));

        assertEquals(LATTICE.cellAt(0, 0), SpawnHex.of(LAND_SPAWNS, world));
    }

    @Test
    void theNearestSpawnHexToTheCentreIsChosen() {
        WorldLayout world = world(LAND, LATTICE.cellAt(2, -1), LATTICE.cellAt(0, 1));

        assertEquals(LATTICE.cellAt(0, 1), SpawnHex.of(LAND_SPAWNS, world));
    }

    /** (1, -1) comes before (-1, 1) row by row. */
    @Test
    void aTieGoesToTheFirstCellInRowOrder() {
        WorldLayout world = world(LAND, LATTICE.cellAt(-1, 1), LATTICE.cellAt(1, -1));

        assertEquals(LATTICE.cellAt(1, -1), SpawnHex.of(LAND_SPAWNS, world));
    }

    @Test
    void anyOfSeveralSpawnBiomesCounts() {
        HexGraph landOrHills = HexGraph.of(graph().spawn(LAND, HILLS).graph());
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), SEA));
        biomes.set(LATTICE.cellAt(2, 0), LAND);
        biomes.set(LATTICE.cellAt(-1, 0), HILLS);

        assertEquals(LATTICE.cellAt(-1, 0), SpawnHex.of(landOrHills, new WorldLayout(RADIUS, biomes)));
    }

    @Test
    void aGraphWithoutSpawnBiomesIsRejected() {
        HexGraph noSpawn = HexGraph.of(graph().graph());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> SpawnHex.of(noSpawn, world(LAND, 0)));

        assertTrue(error.getMessage().contains("\"spawn\": true"), error.getMessage());
    }

    @Test
    void aWorldWithoutAnySpawnBiomeHexIsRejected() {
        WorldLayout allSea = new WorldLayout(RADIUS, Collections.nCopies(LATTICE.cellCount(), SEA));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> SpawnHex.of(LAND_SPAWNS, allSea));

        assertTrue(error.getMessage().contains(LAND.toString()), error.getMessage());
    }

    private static TinyGraphs graph() {
        return new TinyGraphs().biome(SEA, ONE_HEX_BLOCKS, MAX_BLOCKS).biome(LAND, ONE_HEX_BLOCKS, MAX_BLOCKS).biome(HILLS, ONE_HEX_BLOCKS, MAX_BLOCKS)
            .pair(SEA, LAND).pair(SEA, HILLS).pair(LAND, HILLS).border(SEA);
    }

    /** Sea everywhere but the given cells. */
    private static WorldLayout world(BiomeId biome, int... cells) {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), SEA));
        for (int cell : cells) {
            biomes.set(cell, biome);
        }
        return new WorldLayout(RADIUS, biomes);
    }
}
