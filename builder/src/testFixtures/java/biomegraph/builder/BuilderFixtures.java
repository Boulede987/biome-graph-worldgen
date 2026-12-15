package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;

import java.util.List;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.ElongatedShape;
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

    /**
     * Every kind of rule on a radius-5 map: SHORE elongated, LAND needs SHORE or the map edge, HILLS
     * needs HILLS (met inside any region of 2+ hexes) or LAND, SEA may not touch HILLS.
     */
    public static final BiomeGraph RULE_MIX = new TinyGraphs()
        .biome(SEA, 100, 900).biome(SHORE, 300, 600, new ElongatedShape(1.2))
        .biome(LAND, 200, 500, TinyGraphs.LOOSE, new Requirement(List.of(SHORE, BiomeGraph.BORDER)))
        .biome(HILLS, 200, 400, TinyGraphs.LOOSE, new Requirement(List.of(HILLS, LAND)))
        .pair(SEA, SHORE).pair(SEA, LAND).pair(SHORE, LAND).pair(SHORE, HILLS).pair(LAND, HILLS).border(SEA, SHORE).graph();

    /**
     * No world at radius 5 (91 hexes): SEA regions hold at most 4 hexes, LAND regions 1, and two
     * regions of one biome may not touch.
     */
    public static final BiomeGraph NO_WORLD = new TinyGraphs()
        .biome(SEA, 100, 200).biome(LAND, 100, 100).pair(SEA, LAND).border(SEA).graph();
    public static final int NO_WORLD_RADIUS = 5;

    /** Budgets sized for maps of a few hundred hexes. */
    public static final BuildSettings SMALL_MAP = new BuildSettings(20_000, 3.0, 4_000, List.of(0.5, 0.8, 1.1, 1.4, 1.7), 30);

    private BuilderFixtures() {
    }
}
