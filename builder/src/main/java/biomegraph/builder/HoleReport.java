package biomegraph.builder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import biomegraph.graph.BiomeId;

/** Holes grouped by the biomes around them and their verdict, largest groups first: the biome pairs worth loosening. */
public final class HoleReport {

    static final int GROUPS_SHOWN = 10;
    private static final String INDENT = "  ";

    private HoleReport() {
    }

    private record Group(List<BiomeId> around, HoleVerdict verdict, List<BiomeId> candidates, int holes, int hexes) {

        /** Candidates differ between holes on the rim and inland, or by depth: the group lists every one seen. */
        Group plus(Hole hole) {
            List<BiomeId> union = new ArrayList<>(candidates);
            hole.candidates().stream().filter(candidate -> !union.contains(candidate)).forEach(union::add);
            return new Group(around, verdict, union, holes + 1, hexes + hole.size());
        }

        String key() {
            return around.stream().map(BiomeId::toString).collect(Collectors.joining(" | "));
        }

        String line() {
            String legal = candidates.isEmpty() ? "" : " (legal: " + candidates.stream().map(BiomeId::toString).collect(Collectors.joining(", ")) + ")";
            return INDENT + key() + ": " + holes + " holes, " + hexes + " hexes, " + verdict + legal;
        }
    }

    public static List<String> lines(List<Hole> holes) {
        if (holes.isEmpty()) {
            return List.of("holes: none");
        }
        List<String> lines = new ArrayList<>();
        lines.add(header(holes));
        List<Group> groups = groups(holes);
        groups.stream().limit(GROUPS_SHOWN).forEach(group -> lines.add(group.line()));
        if (groups.size() > GROUPS_SHOWN) {
            lines.add(INDENT + (groups.size() - GROUPS_SHOWN) + " more groups");
        }
        return lines;
    }

    private static String header(List<Hole> holes) {
        Map<HoleVerdict, Integer> byVerdict = new EnumMap<>(HoleVerdict.class);
        holes.forEach(hole -> byVerdict.merge(hole.verdict(), 1, Integer::sum));
        String verdicts = byVerdict.entrySet().stream().map(entry -> entry.getKey() + " " + entry.getValue()).collect(Collectors.joining(", "));
        int hexes = holes.stream().mapToInt(Hole::size).sum();
        return "holes: " + holes.size() + " holes, " + hexes + " hexes; " + verdicts;
    }

    private static List<Group> groups(List<Hole> holes) {
        Map<String, Group> groups = new LinkedHashMap<>();
        for (Hole hole : holes) {
            Group empty = new Group(hole.around(), hole.verdict(), hole.candidates(), 0, 0);
            groups.merge(empty.key() + " " + hole.verdict(), empty.plus(hole), (current, added) -> current.plus(hole));
        }
        return groups.values().stream()
            .sorted(Comparator.comparingInt(Group::hexes).reversed().thenComparing(Comparator.comparingInt(Group::holes).reversed())
                .thenComparing(Group::key).thenComparing(Group::verdict))
            .toList();
    }
}
