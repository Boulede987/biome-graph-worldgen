package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.TinyGraphs;
import biomegraph.hex.HexLattice;
import biomegraph.tier1.HexGraph;

/** Radius 1: the centre is the hole, the six rim hexes are claimed around it. */
class HoleCensusTest {

    private static final int RADIUS = 1;
    /** Graph order sorts by id: land, sea, shore; one region per biome, region index = biome index. */
    private static final int LAND_REGION = 0;
    private static final int SEA_REGION = 1;
    private static final int SHORE_REGION = 2;
    private static final int RING_HALF = 3;
    private static final int HOLE_SIZE = 1;

    /** SHORE is the only buffer between SEA and LAND: 1 hex or more in SMALL_SHORE, 25 or more in LARGE_SHORE. */
    private static final BiomeGraph SMALL_SHORE = coast(100);
    private static final BiomeGraph LARGE_SHORE = coast(500);

    private final HexLattice lattice = HexLattice.of(RADIUS);
    private final int centre = lattice.cellAt(0, 0);

    @Test
    void aHoleWithoutAnyLegalBiomeHasNoFiller() {
        BiomeGraph noBuffer = new TinyGraphs().biome(SEA, 100, 1000).biome(SHORE, 100, 1000).biome(LAND, 100, 1000)
            .border(SEA, SHORE, LAND).graph();
        Partition walled = ringOf(noBuffer, SEA_REGION, LAND_REGION);

        Hole hole = onlyHole(walled);

        assertEquals(new Hole(HOLE_SIZE, false, List.of(LAND, SEA), HoleVerdict.NO_FILLER, List.of()), hole);
    }

    @Test
    void aHoleWhoseOnlyLegalBiomeIsTooLargeIsTooSmall() {
        Hole hole = onlyHole(ringOf(LARGE_SHORE, SEA_REGION, LAND_REGION));

        assertEquals(new Hole(HOLE_SIZE, false, List.of(LAND, SEA), HoleVerdict.TOO_SMALL, List.of(SHORE)), hole);
    }

    @Test
    void aHoleALegalNewCopyFitsIsFillable() {
        Hole hole = onlyHole(ringOf(SMALL_SHORE, SEA_REGION, LAND_REGION));

        assertEquals(new Hole(HOLE_SIZE, false, List.of(LAND, SEA), HoleVerdict.FILLABLE, List.of(SHORE)), hole);
    }

    @Test
    void aHoleANeighbouringRegionCanGrowIntoIsFillable() {
        Hole hole = onlyHole(ringOf(SMALL_SHORE, SEA_REGION, SHORE_REGION));

        assertEquals(new Hole(HOLE_SIZE, false, List.of(SEA, SHORE), HoleVerdict.FILLABLE, List.of(SEA, SHORE)), hole);
    }

    @Test
    void aFullMapHasNoHoles() {
        Partition partition = ringOf(SMALL_SHORE, SEA_REGION, SHORE_REGION);
        partition.assign(centre, SHORE_REGION);

        assertEquals(List.of(), HoleCensus.of(partition));
    }

    private static BiomeGraph coast(int shoreMinBlocks) {
        return new TinyGraphs().biome(SEA, 100, 1000).biome(SHORE, shoreMinBlocks, 1000).biome(LAND, 100, 1000)
            .pair(SEA, SHORE).pair(SHORE, LAND).border(SEA, SHORE, LAND).graph();
    }

    /** Three rim hexes hold one region, the other three the second. */
    private Partition ringOf(BiomeGraph graph, int firstRegion, int secondRegion) {
        RegionPlan plan = new RegionPlan(List.of(LAND_REGION, SEA_REGION, SHORE_REGION), List.of(1, 1, 1));
        Partition partition = new Partition(HexGraph.of(graph), lattice, plan);
        int[] ring = lattice.neighbours(centre);
        for (int side = 0; side < ring.length; side++) {
            partition.assign(ring[side], side < RING_HALF ? firstRegion : secondRegion);
        }
        return partition;
    }

    private static Hole onlyHole(Partition partition) {
        List<Hole> holes = HoleCensus.of(partition);
        assertEquals(1, holes.size(), "holes " + holes);
        return holes.get(0);
    }
}
