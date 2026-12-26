package biomegraph.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

class BiomeGraphTest {

    private static final BiomeId PLAINS = BiomeId.parse("minecraft:plains");
    private static final BiomeId DESERT = BiomeId.parse("minecraft:desert");
    private static final ReliefId FLAT = ReliefId.parse("test:relief/flat");
    private static final BiomeNode PLAINS_NODE = new BiomeNode(PLAINS, new WidthRange(100, 200), OptionalInt.empty(), new CompactShape(1.5), List.of());

    @Test
    void aSpawnBiomeMustBeInTheGraph() {
        GraphRuleException error = assertThrows(GraphRuleException.class,
            () -> new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)), new TreeSet<>(List.of(DESERT))));

        assertEquals(DESERT + ", field spawn: is not a declared biome", error.getMessage());
    }

    @Test
    void reliefsMustBeGivenForAGraphBiome() {
        GraphRuleException error = assertThrows(GraphRuleException.class,
            () -> new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)), new TreeSet<>(), Map.of(DESERT, List.of(FLAT))));

        assertEquals(DESERT + ", field reliefs: is not a declared biome", error.getMessage());
    }

    @Test
    void reliefsTakePartInEquality() {
        BiomeGraph flat = new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)), new TreeSet<>(), Map.of(PLAINS, List.of(FLAT)));
        BiomeGraph none = new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)), new TreeSet<>());

        assertNotEquals(flat, none);
    }

    @Test
    void spawnBiomesTakePartInEquality() {
        BiomeGraph withSpawn = new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)), new TreeSet<>(List.of(PLAINS)));
        BiomeGraph withoutSpawn = new BiomeGraph(List.of(PLAINS_NODE), List.of(), new TreeSet<>(List.of(PLAINS)));

        assertNotEquals(withSpawn, withoutSpawn);
    }
}
