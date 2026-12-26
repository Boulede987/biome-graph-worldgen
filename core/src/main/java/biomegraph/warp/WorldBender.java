package biomegraph.warp;

import java.util.ArrayList;
import java.util.List;

import biomegraph.hex.HexBlockMapping;
import biomegraph.hex.HexLattice;
import biomegraph.layout.LayoutHash;
import biomegraph.layout.LayoutRegions;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/** Bends and jitters a generated world at the strongest scale that keeps it legal; stops when none does. */
public final class WorldBender {

    private static final long JITTER_SALT = 0x6A09_E667_F3BC_C909L;

    private WorldBender() {
    }

    public static BentWorld bend(HexGraph graph, WorldLayout layout, long seed, WarpSettings settings, int threads) {
        List<String> failures = new ArrayList<>();
        for (double scale : settings.scalesStrongestFirst()) {
            BentWorld attempt = attemptWithContext(graph, layout, seed, scale, settings, threads);
            if (attempt.passes()) {
                return attempt.afterRejecting(failures);
            }
            failures.add("scale " + scale + ": " + attempt.violations().size() + " broken rules, first: " + attempt.violations().get(0));
        }
        throw new IllegalStateException("seed " + seed + ", world " + LayoutHash.of(layout) + ": no bend and jitter scale keeps the world legal; "
            + String.join("; ", failures));
    }

    /** Any failure while shaping names the seed, world and scale it happened at. */
    private static BentWorld attemptWithContext(HexGraph graph, WorldLayout layout, long seed, double scale, WarpSettings settings, int threads) {
        try {
            return attempt(graph, layout, seed, scale, settings, threads);
        } catch (RuntimeException failure) {
            throw new IllegalStateException("seed " + seed + ", world " + LayoutHash.of(layout) + ", scale " + scale + ": shaping the borders failed: " + failure,
                failure);
        }
    }

    public static BentWorld attempt(HexGraph graph, WorldLayout layout, long seed, double scale, WarpSettings settings, int threads) {
        HexBlockMapping mapping = HexBlockMapping.standard(layout.radius());
        LayoutRegions regions = LayoutRegions.of(layout, HexLattice.of(layout.radius()));
        BorderWarp warp = BorderWarp.of(seed, settings.bendStrengthBlocks() * scale, settings);
        JitteredHexes hexes = JitteredHexes.draw(seed ^ JITTER_SALT, settings.jitter().scaled(scale), mapping);
        CellRaster raster = CellRasterizer.render(mapping, warp, hexes, threads);
        RegionPieces cleaned = SpeckAbsorber.absorb(raster, regions, speckQuarts(mapping));
        List<BendViolation> violations = new ArrayList<>(gapViolations(hexes, layout));
        violations.addAll(BendCheck.violations(graph, layout, regions, mapping, cleaned));
        return new BentWorld(new BentMap(cleaned.raster(), warp, mapping), scale, violations, List.of());
    }

    private static List<BendViolation> gapViolations(JitteredHexes hexes, WorldLayout layout) {
        return hexes.gapsNextToMap().stream().map(gap -> new BendViolation(BendRule.GAP, layout.biomeByCell().get(gap.cell()),
            "jittered outlines leave block " + gap.blockX() + ", " + gap.blockZ() + " in no hex, next to hex " + gap.cell())).toList();
    }

    /** Pieces under the area rule's tolerance of one hexagon are specks. */
    private static int speckQuarts(HexBlockMapping mapping) {
        return (int) (BendCheck.AREA_TOLERANCE_HEXES * mapping.hexAreaBlocks() / CellRaster.QUART_AREA_BLOCKS);
    }
}
