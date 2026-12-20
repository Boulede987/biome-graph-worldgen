package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Radius-2 maps: a centre, its ring of six, and an outer ring of twelve sea hexes. */
class DeletedBiomeReplacementTest {

    private static final int RADIUS = 2;
    private static final HexLattice LATTICE = HexLattice.of(RADIUS);
    private static final int ONE_HEX_BLOCKS = 100;
    private static final int MAX_BLOCKS = 400;
    private static final BiomeId GONE = BiomeId.parse("test:gone");
    private static final BiomeId ALSO_GONE = BiomeId.parse("test:also_gone");
    private static final HexGraph GRAPH = HexGraph.of(graph());
    private static final int[][] RING = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
    private static final int CENTRE = LATTICE.cellAt(0, 0);

    @Test
    void aPatchTakesTheBiomeSharingMostEdgesWithIt() {
        WorldLayout world = world(GONE, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.HILLS, TinyGraphs.HILLS);

        WorldLayout replaced = DeletedBiomeReplacement.replace(GRAPH, world);

        assertEquals(withCentre(world, TinyGraphs.LAND), replaced);
    }

    /** Three edges each: hills comes first in the graph, which sorts biomes by id. */
    @Test
    void aTieGoesToTheBiomeFirstInTheGraph() {
        WorldLayout world = world(GONE, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.HILLS, TinyGraphs.HILLS, TinyGraphs.HILLS);

        WorldLayout replaced = DeletedBiomeReplacement.replace(GRAPH, world);

        assertEquals(withCentre(world, TinyGraphs.HILLS), replaced);
    }

    /**
     * Centre and ring hex 0 form one patch: 7 edges with land, 3 with the sea. Alone, ring hex 0
     * would become sea (3 sea, 2 land); as part of the patch it becomes land.
     */
    @Test
    void aPatchTakesOneBiomeAsAWhole() {
        WorldLayout world = world(GONE, GONE, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND);

        WorldLayout replaced = DeletedBiomeReplacement.replace(GRAPH, world);

        assertEquals(world(TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.LAND), replaced);
    }

    /** The centre touches only the deleted ring, so it waits until the ring has become sea. */
    @Test
    void aPatchWithOnlyDeletedNeighboursWaitsForThemToBeReplaced() {
        WorldLayout world = world(ALSO_GONE, GONE, GONE, GONE, GONE, GONE, GONE);

        WorldLayout replaced = DeletedBiomeReplacement.replace(GRAPH, world);

        assertEquals(new WorldLayout(RADIUS, Collections.nCopies(LATTICE.cellCount(), TinyGraphs.SEA)), replaced);
    }

    @Test
    void aWorldWithNoDeletedBiomeIsReturnedAsItIs() {
        WorldLayout world = world(TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.HILLS, TinyGraphs.LAND, TinyGraphs.LAND, TinyGraphs.HILLS, TinyGraphs.LAND);

        assertEquals(world, DeletedBiomeReplacement.replace(GRAPH, world));
    }

    @Test
    void aWorldWithNoBiomeLeftInTheGraphIsRejected() {
        WorldLayout allGone = new WorldLayout(RADIUS, Collections.nCopies(LATTICE.cellCount(), GONE));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> DeletedBiomeReplacement.replace(GRAPH, allGone));

        assertTrue(error.getMessage().contains(GONE.toString()), error.getMessage());
    }

    private static BiomeGraph graph() {
        return new TinyGraphs().biome(TinyGraphs.SEA, ONE_HEX_BLOCKS, MAX_BLOCKS).biome(TinyGraphs.LAND, ONE_HEX_BLOCKS, MAX_BLOCKS)
            .biome(TinyGraphs.HILLS, ONE_HEX_BLOCKS, MAX_BLOCKS).pair(TinyGraphs.SEA, TinyGraphs.LAND).pair(TinyGraphs.SEA, TinyGraphs.HILLS)
            .pair(TinyGraphs.LAND, TinyGraphs.HILLS).border(TinyGraphs.SEA).graph();
    }

    /** Sea on the outer ring, then the centre and the six ring hexes in walking order. */
    private static WorldLayout world(BiomeId centre, BiomeId... ring) {
        List<BiomeId> biomes = new ArrayList<>(Collections.nCopies(LATTICE.cellCount(), TinyGraphs.SEA));
        biomes.set(CENTRE, centre);
        for (int index = 0; index < RING.length; index++) {
            biomes.set(LATTICE.cellAt(RING[index][0], RING[index][1]), ring[index]);
        }
        return new WorldLayout(RADIUS, biomes);
    }

    private static WorldLayout withCentre(WorldLayout world, BiomeId centre) {
        List<BiomeId> biomes = new ArrayList<>(world.biomeByCell());
        biomes.set(CENTRE, centre);
        return new WorldLayout(RADIUS, biomes);
    }
}
