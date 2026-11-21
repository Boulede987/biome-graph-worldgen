package biomegraph.tier1;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

import biomegraph.graph.BiomeId;
import biomegraph.graph.BiomeNode;
import biomegraph.graph.Requirement;

/**
 * Biomes that must touch each other form a map, so their "must touch" graph must be planar. Only
 * single-alternative requirements are certain contacts. This checks Euler's necessary bound per
 * connected group (edges <= 3 * biomes - 6), not full planarity.
 */
public final class PlanarityCheck implements GraphCheck {

    private static final String NAME = "planarity";
    private static final int SMALLEST_BOUNDED_GROUP = 3;
    private static final int EDGES_PER_BIOME = 3;
    private static final int EDGE_ALLOWANCE = 6;

    @Override
    public List<Violation> check(HexGraph graph) {
        Map<BiomeId, SortedSet<BiomeId>> contacts = certainContacts(graph.biomes());
        List<Violation> violations = new ArrayList<>();
        for (SortedSet<BiomeId> group : groups(contacts)) {
            checkGroup(group, contacts, violations);
        }
        return violations;
    }

    private static Map<BiomeId, SortedSet<BiomeId>> certainContacts(List<BiomeNode> biomes) {
        Map<BiomeId, SortedSet<BiomeId>> contacts = new TreeMap<>();
        for (BiomeNode biome : biomes) {
            biome.requirements().stream()
                .map(Requirement::alternatives)
                .filter(alternatives -> alternatives.size() == 1)
                .forEach(alternatives -> link(contacts, biome.id(), alternatives.get(0)));
        }
        return contacts;
    }

    private static void link(Map<BiomeId, SortedSet<BiomeId>> contacts, BiomeId first, BiomeId second) {
        contacts.computeIfAbsent(first, key -> new TreeSet<>()).add(second);
        contacts.computeIfAbsent(second, key -> new TreeSet<>()).add(first);
    }

    private static List<SortedSet<BiomeId>> groups(Map<BiomeId, SortedSet<BiomeId>> contacts) {
        List<SortedSet<BiomeId>> groups = new ArrayList<>();
        SortedSet<BiomeId> seen = new TreeSet<>();
        for (BiomeId start : contacts.keySet()) {
            if (!seen.contains(start)) {
                groups.add(groupFrom(start, contacts, seen));
            }
        }
        return groups;
    }

    private static SortedSet<BiomeId> groupFrom(BiomeId start, Map<BiomeId, SortedSet<BiomeId>> contacts, SortedSet<BiomeId> seen) {
        SortedSet<BiomeId> group = new TreeSet<>();
        Deque<BiomeId> frontier = new ArrayDeque<>(List.of(start));
        seen.add(start);
        while (!frontier.isEmpty()) {
            visit(frontier.removeFirst(), contacts, seen, group, frontier);
        }
        return group;
    }

    private static void visit(BiomeId biome, Map<BiomeId, SortedSet<BiomeId>> contacts, SortedSet<BiomeId> seen,
                              SortedSet<BiomeId> group, Deque<BiomeId> frontier) {
        group.add(biome);
        contacts.get(biome).stream().filter(seen::add).forEach(frontier::addLast);
    }

    private static void checkGroup(SortedSet<BiomeId> group, Map<BiomeId, SortedSet<BiomeId>> contacts, List<Violation> violations) {
        int biomes = group.size();
        int edges = group.stream().mapToInt(biome -> contacts.get(biome).size()).sum() / 2;
        if (biomes >= SMALLEST_BOUNDED_GROUP && edges > EDGES_PER_BIOME * biomes - EDGE_ALLOWANCE) {
            violations.add(new Violation(NAME, group + " need " + edges + " mutual contacts; " + biomes
                + " biomes on a map can share at most " + (EDGES_PER_BIOME * biomes - EDGE_ALLOWANCE)));
        }
    }
}
