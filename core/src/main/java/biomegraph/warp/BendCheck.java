package biomegraph.warp;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;
import biomegraph.hex.HexBlockMapping;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;
import biomegraph.warp.RasterRegions.RegionPair;

/**
 * Whether a bent raster still shows the hex layout's regions as the player will see them: every region
 * present and in one piece, no two regions of one biome joined, no contact the graph forbids, each
 * area within 5% of one hexagon of its hex area plus the grid's rounding along its border, and each
 * required contact still at least one hex side long. The 5% is absolute, so large biomes get no more
 * leeway in true area than small ones.
 */
final class BendCheck {

    static final double AREA_TOLERANCE_HEXES = 0.05;
    /**
     * On top of it, the 4-block grid's rounding: a wavy border cuts quarts at random, so a region's
     * quart count wanders by about 0.29 quart per square root of its border length in quart edges
     * (measured, 910 regions); 1.5 of those per root edge is about five times that spread. The shapes
     * themselves keep their area exactly.
     */
    private static final double GRID_ROUNDING_QUARTS_PER_ROOT_EDGE = 1.5;

    private BendCheck() {
    }

    /** {@code pieces} labels the raster by {@code layoutRegions}, the layout's regions. */
    static List<BendViolation> violations(HexGraph graph, WorldLayout layout, LayoutRegions layoutRegions, HexBlockMapping mapping, RegionPieces pieces) {
        Regions regions = Regions.of(layout, layoutRegions);
        RasterRegions bent = RasterRegions.of(pieces);
        List<BendViolation> violations = new ArrayList<>();
        for (int region = 0; region < regions.count(); region++) {
            checkRegion(graph.graph(), mapping, regions, bent, region, violations);
        }
        bent.sharedQuartEdges().keySet().forEach(pair -> checkContact(graph.graph(), regions, bent, pair, violations));
        return List.copyOf(violations);
    }

    private static void checkRegion(BiomeGraph graph, HexBlockMapping mapping, Regions regions, RasterRegions bent, int region, List<BendViolation> violations) {
        BiomeId biome = regions.biome(region);
        String name = regions.name(region);
        if (bent.samples(region) == 0) {
            violations.add(new BendViolation(BendRule.LOST, biome, name + " shows on no quart"));
            return;
        }
        if (bent.pieces(region) > 1) {
            violations.add(new BendViolation(BendRule.SPLIT, biome, name + " falls into " + bent.pieces(region) + " pieces"));
        }
        checkArea(mapping, regions, bent, region, violations);
        graph.node(biome).requirements().forEach(requirement -> checkRequirement(mapping, regions, bent, region, requirement, violations));
    }

    private static void checkArea(HexBlockMapping mapping, Regions regions, RasterRegions bent, int region, List<BendViolation> violations) {
        double hexArea = regions.cells(region) * mapping.hexAreaBlocks();
        double bentArea = (double) bent.samples(region) * CellRaster.QUART_AREA_BLOCKS;
        double tolerance = AREA_TOLERANCE_HEXES * mapping.hexAreaBlocks()
            + GRID_ROUNDING_QUARTS_PER_ROOT_EDGE * CellRaster.QUART_AREA_BLOCKS * Math.sqrt(bent.borderQuartEdges(region));
        if (Math.abs(bentArea - hexArea) > tolerance) {
            violations.add(new BendViolation(BendRule.AREA, regions.biome(region), String.format(Locale.ROOT,
                "%s covers %.0f square blocks, its %d hexes %.0f; allowed difference %.0f", regions.name(region), bentArea, regions.cells(region), hexArea, tolerance)));
        }
    }

    private static void checkRequirement(HexBlockMapping mapping, Regions regions, RasterRegions bent, int region, Requirement requirement,
                                         List<BendViolation> violations) {
        int quartEdges = 0;
        for (Map.Entry<RegionPair, Integer> contact : bent.sharedQuartEdges().entrySet()) {
            quartEdges += edgesToAlternative(regions, bent, region, requirement, contact.getKey(), contact.getValue());
        }
        double lengthBlocks = (double) quartEdges * CellRaster.QUART_BLOCKS;
        if (lengthBlocks < mapping.hexSideBlocks()) {
            violations.add(new BendViolation(BendRule.REQUIRED_CONTACT, regions.biome(region), String.format(Locale.ROOT,
                "%s shares %.0f blocks of border with %s, less than one hex side (%.0f)", regions.name(region), lengthBlocks, requirement.alternatives(),
                mapping.hexSideBlocks())));
        }
    }

    /** The pair's edges when it joins {@code region} to a region of one of the alternatives (the outside counts as the border); else 0. */
    private static int edgesToAlternative(Regions regions, RasterRegions bent, int region, Requirement requirement, RegionPair pair, int edges) {
        if (pair.low() != region && pair.high() != region) {
            return 0;
        }
        int other = pair.low() == region ? pair.high() : pair.low();
        BiomeId otherBiome = other == bent.outside() ? BiomeGraph.BORDER : regions.biome(other);
        return requirement.alternatives().contains(otherBiome) ? edges : 0;
    }

    private static void checkContact(BiomeGraph graph, Regions regions, RasterRegions bent, RegionPair pair, List<BendViolation> violations) {
        BiomeId first = regions.biome(pair.low());
        if (pair.high() == bent.outside()) {
            if (!graph.borderNeighbours().contains(first)) {
                violations.add(new BendViolation(BendRule.FORBIDDEN_CONTACT, first, regions.name(pair.low()) + " touches the border"));
            }
            return;
        }
        BiomeId second = regions.biome(pair.high());
        if (first.equals(second)) {
            violations.add(new BendViolation(BendRule.JOINED, first, regions.name(pair.low()) + " joins " + regions.name(pair.high())));
        } else if (!graph.allowedNeighbours(first).contains(second)) {
            violations.add(new BendViolation(BendRule.FORBIDDEN_CONTACT, first, regions.name(pair.low()) + " touches " + second + " " + regions.name(pair.high())));
        }
    }

    /** Biome, size and first hex of each layout region. */
    private record Regions(LayoutRegions layoutRegions, BiomeId[] biomeOfRegion, int[] cellsOfRegion, int[] firstCellOfRegion) {

        static Regions of(WorldLayout layout, LayoutRegions layoutRegions) {
            int count = layoutRegions.regionCount();
            Regions regions = new Regions(layoutRegions, new BiomeId[count], new int[count], new int[count]);
            for (int cell = layout.biomeByCell().size() - 1; cell >= 0; cell--) {
                regions.add(cell, layout.biomeByCell().get(cell));
            }
            return regions;
        }

        /** Cells are added last to first, so each region ends with its first cell. */
        private void add(int cell, BiomeId biome) {
            int region = layoutRegions.regionOf(cell);
            biomeOfRegion[region] = biome;
            cellsOfRegion[region]++;
            firstCellOfRegion[region] = cell;
        }

        int count() {
            return biomeOfRegion.length;
        }

        BiomeId biome(int region) {
            return biomeOfRegion[region];
        }

        int cells(int region) {
            return cellsOfRegion[region];
        }

        String name(int region) {
            return "region at hex " + firstCellOfRegion[region];
        }
    }
}
