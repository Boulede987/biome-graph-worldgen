package biomegraph.solver;

import java.util.Comparator;

/** One user rule that the solver can switch off to explain a conflict. */
public record RuleSwitch(RuleKind kind, String subject) implements Comparable<RuleSwitch> {

    private static final Comparator<RuleSwitch> ORDER = Comparator.comparing(RuleSwitch::kind).thenComparing(RuleSwitch::subject);

    @Override
    public int compareTo(RuleSwitch other) {
        return ORDER.compare(this, other);
    }

    @Override
    public String toString() {
        return kind + " " + subject;
    }
}
