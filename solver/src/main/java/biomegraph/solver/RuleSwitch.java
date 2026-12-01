package biomegraph.solver;

import java.util.Comparator;
import java.util.stream.Collectors;

import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;

/** One graph rule the conflict search can switch off; switching it off relaxes the graph. */
public record RuleSwitch(SwitchKind kind, String subject) implements Comparable<RuleSwitch> {

    private static final Comparator<RuleSwitch> ORDER = Comparator.comparing(RuleSwitch::kind).thenComparing(RuleSwitch::subject);

    public static RuleSwitch sizeRange(BiomeId biome) {
        return new RuleSwitch(SwitchKind.SIZE_RANGE, biome.toString());
    }

    /** Off: the two biomes may touch. */
    public static RuleSwitch forbiddenPair(BiomeId first, BiomeId second) {
        BiomeId lower = first.compareTo(second) <= 0 ? first : second;
        BiomeId upper = lower == first ? second : first;
        return new RuleSwitch(SwitchKind.FORBIDDEN_PAIR, lower + " / " + upper);
    }

    public static RuleSwitch requirement(BiomeId biome, Requirement requirement) {
        String alternatives = requirement.alternatives().stream().map(BiomeId::toString).collect(Collectors.joining(" or "));
        return new RuleSwitch(SwitchKind.REQUIREMENT, biome + " needs " + alternatives);
    }

    public static RuleSwitch shape(BiomeId biome) {
        return new RuleSwitch(SwitchKind.SHAPE, biome.toString());
    }

    /** Off: the biome may sit on the map's rim. */
    public static RuleSwitch borderLegality(BiomeId biome) {
        return new RuleSwitch(SwitchKind.BORDER_LEGALITY, biome.toString());
    }

    @Override
    public int compareTo(RuleSwitch other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return kind + " " + subject;
    }
}
