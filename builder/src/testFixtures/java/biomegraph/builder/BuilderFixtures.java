package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;

import java.util.List;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.Requirement;
import biomegraph.graph.TinyGraphs;

/** Graphs and settings shared by the builder tests, kept in one place so no test class depends on another. */
public final class BuilderFixtures {

    /** A chain SEA - SHORE - LAND - HILLS: depths 1 to 4, LAND needs SHORE. */
    public static final BiomeGraph CHAIN = new TinyGraphs()
        .biome(SEA, 100, 900).biome(SHORE, 100, 500)
        .biome(LAND, 100, 300, TinyGraphs.LOOSE, new Requirement(List.of(SHORE))).biome(HILLS, 100, 300)
        .pair(SEA, SHORE).pair(SHORE, LAND).pair(LAND, HILLS).border(SEA).graph();

    /**
     * Three border biomes that may all touch, 400 to 500 blocks wide (16 to 25 hexes) each: at most
     * 75 hexes in one region per biome, so a radius-5 map (91 hexes) needs copies.
     */
    public static final BiomeGraph TRIO = new TinyGraphs()
        .biome(SEA, 400, 500).biome(SHORE, 400, 500).biome(LAND, 400, 500)
        .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).border(SEA, SHORE, LAND).graph();
    public static final int TRIO_RADIUS = 5;
    /** High enough that the plan itself draws copies at TRIO_RADIUS. */
    public static final double TRIO_COPY_FILL = 0.8;

    /** Step budgets sized for radius-5 maps. */
    public static final BuildSettings ONE_REGION_PER_BIOME = new BuildSettings(10_000, 200_000, 0);
    public static final BuildSettings WITH_COPIES = new BuildSettings(10_000, 200_000, TRIO_COPY_FILL);

    private BuilderFixtures() {
    }
}
