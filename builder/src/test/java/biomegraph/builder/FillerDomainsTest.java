package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.BitSet;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** CHAIN: SEA - SHORE - LAND - HILLS, one region per biome, region index = biome index. */
class FillerDomainsTest {

    /** Deep enough that every hex near the centre may hold LAND (depth 3) and HILLS sits legally beside it. */
    private static final int RADIUS = 5;
    private static final int OPPOSITE_SIDE = 3;
    private static final HexGraph GRAPH = HexGraph.of(BuilderFixtures.CHAIN);
    private static final int SEA = Partitions.biomeIndex(GRAPH, TinyGraphs.SEA);
    private static final int SHORE = Partitions.biomeIndex(GRAPH, TinyGraphs.SHORE);
    private static final int LAND = Partitions.biomeIndex(GRAPH, TinyGraphs.LAND);
    private static final int HILLS = Partitions.biomeIndex(GRAPH, TinyGraphs.HILLS);

    private final HexLattice lattice = HexLattice.of(RADIUS);
    private final Partition partition = Partitions.onePerBiome(GRAPH, lattice);
    private final int centre = lattice.cellAt(0, 0);
    private final int firstSide = lattice.neighbours(centre)[0];
    private final int oppositeSide = lattice.neighbours(centre)[OPPOSITE_SIDE];

    @Test
    void aClaimLeavesItsNeighboursOnlyTheBiomesLegalBesideIt() {
        partition.assign(centre, SEA);

        assertEquals(deepEnoughAmong(firstSide, SEA, SHORE), partition.fillers(firstSide));
    }

    @Test
    void clearingTheClaimRestoresTheNeighboursDomain() {
        partition.assign(centre, SEA);

        partition.clear(centre);

        assertEquals(deepEnoughAmong(firstSide, SEA, SHORE, LAND, HILLS), partition.fillers(firstSide));
    }

    @Test
    void aHexBetweenTwoBiomesWithNoBufferIsDead() {
        partition.assign(firstSide, SEA);

        partition.assign(oppositeSide, HILLS);

        assertTrue(partition.fillers(centre).isEmpty());
        assertEquals(1, partition.deadCells());
    }

    @Test
    void aHexWithABufferBiomeLeftIsAlive() {
        partition.assign(firstSide, SEA);

        partition.assign(oppositeSide, LAND);

        assertEquals(deepEnoughAmong(centre, SHORE), partition.fillers(centre));
        assertEquals(0, partition.deadCells());
    }

    @Test
    void aDeadHexRevivesWhenTheBlockingNeighbourLeaves() {
        partition.assign(firstSide, SEA);
        partition.assign(oppositeSide, HILLS);

        partition.clear(oppositeSide);

        assertEquals(0, partition.deadCells());
    }

    @Test
    void rimHexesAdmitOnlyBorderBiomes() {
        int rimCell = IntStream.range(0, lattice.cellCount()).filter(cell -> lattice.outsideEdgeCount(cell) > 0).findFirst().orElseThrow();

        assertEquals(deepEnoughAmong(rimCell, SEA), partition.fillers(rimCell));
    }

    @Test
    void aClaimThatEmptiesANeighboursDomainIsFlagged() {
        partition.assign(firstSide, SEA);

        assertTrue(partition.wouldKillNeighbour(oppositeSide, HILLS));
        assertFalse(partition.wouldKillNeighbour(oppositeSide, LAND));
    }

    @Test
    void aNeighbourAlreadyDeadIsNotCountedAsKilled() {
        partition.assign(firstSide, SEA);
        partition.assign(oppositeSide, HILLS);
        int besideDeadCentre = lattice.neighbours(centre)[1];

        assertFalse(partition.wouldKillNeighbour(besideDeadCentre, SHORE));
    }

    private BitSet deepEnoughAmong(int cell, int... biomes) {
        BitSet expected = new BitSet();
        for (int biome : biomes) {
            expected.set(biome, partition.deepEnough(cell, biome));
        }
        return expected;
    }
}
