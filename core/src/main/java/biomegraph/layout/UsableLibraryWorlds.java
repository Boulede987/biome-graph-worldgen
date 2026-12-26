package biomegraph.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

import biomegraph.tier1.HexGraph;

/**
 * The library worlds a game can start from: those that follow the graph, in their given order. Each
 * world left out is named with its first broken rule, so the user knows which file to repair.
 * {@code usableNames} names each usable world, at the same index.
 */
public record UsableLibraryWorlds(List<WorldLayout> usable, List<String> usableNames, List<String> rejected) {

    public UsableLibraryWorlds {
        if (usable.size() != usableNames.size()) {
            throw new IllegalArgumentException(usable.size() + " usable library worlds, " + usableNames.size() + " names");
        }
        usable = List.copyOf(usable);
        usableNames = List.copyOf(usableNames);
        rejected = List.copyOf(rejected);
    }

    public static UsableLibraryWorlds of(HexGraph graph, SortedMap<String, WorldLayout> worldsByName) {
        List<WorldLayout> usable = new ArrayList<>();
        List<String> usableNames = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        worldsByName.forEach((name, world) -> sort(graph, name, world, usable, usableNames, rejected));
        return new UsableLibraryWorlds(usable, usableNames, rejected);
    }

    private static void sort(HexGraph graph, String name, WorldLayout world, List<WorldLayout> usable, List<String> usableNames, List<String> rejected) {
        List<LayoutViolation> violations = LayoutValidator.violations(graph, world);
        if (violations.isEmpty()) {
            usable.add(world);
            usableNames.add(name);
        } else {
            rejected.add(name + " (" + violations.size() + " broken rules, first: " + violations.get(0) + ")");
        }
    }
}
