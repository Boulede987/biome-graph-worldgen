package biomegraph.builder;

import java.util.List;

import biomegraph.graph.BiomeId;

/** One connected patch of unclaimed cells: its size, the biomes around it (graph order), and the biomes legal there. */
public record Hole(int size, boolean onRim, List<BiomeId> around, HoleVerdict verdict, List<BiomeId> candidates) {

    public Hole {
        around = List.copyOf(around);
        candidates = List.copyOf(candidates);
    }
}
