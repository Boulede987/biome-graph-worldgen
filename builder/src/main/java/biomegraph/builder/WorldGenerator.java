package biomegraph.builder;

import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;

import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * A player seed's world: a valid library world picked by the seed, then varied by a chain of small
 * repaired steps. One random stream, on one thread, and move budgets only, so a seed gives the same
 * world on every machine, as long as the library worlds are given in the same order.
 */
public final class WorldGenerator {

    private final VarietySettings settings;

    public WorldGenerator(VarietySettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public GeneratedWorld generate(HexGraph graph, List<WorldLayout> libraryValidWorlds, long playerSeed) {
        Objects.requireNonNull(graph, "graph");
        if (libraryValidWorlds.isEmpty()) {
            throw new IllegalArgumentException("player seed " + playerSeed + ": no valid library world to start from, so the graph is not shippable");
        }
        requireOneRadius(libraryValidWorlds);
        SplittableRandom random = new SplittableRandom(playerSeed);
        int startIndex = random.nextInt(libraryValidWorlds.size());
        ChainResult chain = new VarietyChain(settings).run(graph, libraryValidWorlds.get(startIndex), random);
        return new GeneratedWorld(chain.layout(), startIndex, chain.keptSteps(), chain.droppedSteps(), chain.movesMade());
    }

    private static void requireOneRadius(List<WorldLayout> worlds) {
        int radius = worlds.get(0).radius();
        for (int index = 1; index < worlds.size(); index++) {
            if (worlds.get(index).radius() != radius) {
                throw new IllegalArgumentException("library world " + index + " has radius " + worlds.get(index).radius() + ", library world 0 has " + radius);
            }
        }
    }
}
