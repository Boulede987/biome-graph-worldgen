package biomegraph.layout;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;

import biomegraph.tier1.HexGraph;

/**
 * The library worlds a game can start from: those that follow the graph, in their given order. Each
 * world left out is named with its first broken rule, so the user knows which file to repair.
 */
public record UsableLibraryWorlds(List<WorldLayout> usable, List<String> rejected) {

    public UsableLibraryWorlds {
        usable = List.copyOf(usable);
        rejected = List.copyOf(rejected);
    }

    public static UsableLibraryWorlds of(HexGraph graph, SortedMap<String, WorldLayout> worldsByName) {
        List<WorldLayout> usable = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        worldsByName.forEach((name, world) -> sort(graph, name, world, usable, rejected));
        return new UsableLibraryWorlds(usable, rejected);
    }

    private static void sort(HexGraph graph, String name, WorldLayout world, List<WorldLayout> usable, List<String> rejected) {
        List<LayoutViolation> violations = LayoutValidator.violations(graph, world);
        if (violations.isEmpty()) {
            usable.add(world);
        } else {
            rejected.add(name + " (" + violations.size() + " broken rules, first: " + violations.get(0) + ")");
        }
    }
}
