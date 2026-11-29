package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.SplittableRandom;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

class SeedPlacementTest {

    private static final int RADIUS = 5;
    private static final long STEPS = 10_000;

    /** A chain SEA - SHORE - LAND - HILLS: depths 1 to 4, LAND needs SHORE. */
    static final BiomeGraph CHAIN = new TinyGraphs()
        .biome(SEA, 100, 900).biome(SHORE, 100, 500)
        .biome(LAND, 100, 300, TinyGraphs.LOOSE, new Requirement(List.of(SHORE))).biome(HILLS, 100, 300)
        .pair(SEA, SHORE).pair(SHORE, LAND).pair(LAND, HILLS).border(SEA).graph();

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void placesOneSeedPerBiomeWithoutConflicts(long seed) {
        Partition partition = new Partition(HexGraph.of(CHAIN), HexLattice.of(RADIUS));

        int conflicts = SeedPlacement.place(partition, new SplittableRandom(seed), STEPS);

        assertEquals(0, conflicts);
        for (int biome = 0; biome < partition.biomeCount(); biome++) {
            assertEquals(1, partition.size(biome), partition.biome(biome).toString());
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5})
    void seedsRespectDepthAndKeepNonBorderBiomesOffTheRim(long seed) {
        Partition partition = new Partition(HexGraph.of(CHAIN), HexLattice.of(RADIUS));

        SeedPlacement.place(partition, new SplittableRandom(seed), STEPS);

        for (int cell = 0; cell < partition.lattice().cellCount(); cell++) {
            int biome = partition.biomeAt(cell);
            if (biome != Partition.UNCLAIMED) {
                assertTrue(partition.deepEnough(cell, biome), partition.biome(biome) + " at cell " + cell);
                assertTrue(partition.borderLegal(biome) || partition.lattice().outsideEdgeCount(cell) == 0, partition.biome(biome) + " on the rim");
            }
        }
    }
}
