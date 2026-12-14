package biomegraph.builder;

import static biomegraph.graph.TinyGraphs.HILLS;
import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import biomegraph.graph.BiomeId;

class HoleReportTest {

    private static final Hole SEA_HILLS_PAIR = new Hole(2, false, List.of(SEA, HILLS), HoleVerdict.NO_FILLER, List.of());
    private static final Hole SEA_HILLS_SINGLE = new Hole(1, false, List.of(SEA, HILLS), HoleVerdict.NO_FILLER, List.of());
    private static final Hole SEA_LAND = new Hole(4, true, List.of(SEA, LAND), HoleVerdict.TOO_SMALL, List.of(SHORE));
    private static final Hole SHORE_ONLY = new Hole(1, false, List.of(SHORE), HoleVerdict.FILLABLE, List.of(SHORE));

    @Test
    void holesAreGroupedByTheirBiomesAndVerdictLargestFirst() {
        List<String> lines = HoleReport.lines(List.of(SHORE_ONLY, SEA_HILLS_SINGLE, SEA_LAND, SEA_HILLS_PAIR));

        assertEquals(List.of(
            "holes: 4 holes, 8 hexes; NO_FILLER 2, TOO_SMALL 1, FILLABLE 1",
            "  test:sea | test:land: 1 holes, 4 hexes, TOO_SMALL (legal: test:shore)",
            "  test:sea | test:hills: 2 holes, 3 hexes, NO_FILLER",
            "  test:shore: 1 holes, 1 hexes, FILLABLE (legal: test:shore)"), lines);
    }

    @Test
    void onlyTheLargestGroupsAreShown() {
        List<Hole> holes = new ArrayList<>();
        for (int group = 0; group <= HoleReport.GROUPS_SHOWN; group++) {
            holes.add(new Hole(1, false, List.of(BiomeId.parse("test:biome_" + group)), HoleVerdict.NO_FILLER, List.of()));
        }

        List<String> lines = HoleReport.lines(holes);

        assertEquals(1 + HoleReport.GROUPS_SHOWN + 1, lines.size());
        assertEquals("  1 more groups", lines.get(lines.size() - 1));
    }

    @Test
    void noHolesGiveOneLine() {
        assertEquals(List.of("holes: none"), HoleReport.lines(List.of()));
    }
}
