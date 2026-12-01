package biomegraph.solver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.Literal;

/** One literal per catalogue rule; a constraint guarded by it holds only while the rule is on. */
public final class RuleSwitches {

    private static final long ON = 1;
    private static final long OFF = 0;

    private final SortedMap<RuleSwitch, BoolVar> literals = new TreeMap<>();
    private final Map<Integer, RuleSwitch> rulesByIndex = new HashMap<>();

    RuleSwitches(CpModel model, RuleCatalog catalog) {
        for (RuleSwitch rule : catalog.rules()) {
            addSwitch(model, rule);
        }
    }

    public Literal literal(RuleSwitch rule) {
        BoolVar literal = literals.get(rule);
        if (literal == null) {
            throw new IllegalArgumentException("no rule " + rule + " in the catalogue");
        }
        return literal;
    }

    Literal[] all() {
        return literals.values().toArray(Literal[]::new);
    }

    void fix(CpModel model, SortedSet<RuleSwitch> kept) {
        requireKnown(kept);
        literals.forEach((rule, literal) -> model.addEquality(literal, kept.contains(rule) ? ON : OFF));
    }

    List<RuleSwitch> rulesOf(List<Integer> literalIndices) {
        return literalIndices.stream().map(this::ruleAt).sorted().toList();
    }

    private void addSwitch(CpModel model, RuleSwitch rule) {
        if (literals.containsKey(rule)) {
            throw new IllegalArgumentException("rule " + rule + " listed twice in the catalogue");
        }
        BoolVar literal = model.newBoolVar(rule.toString());
        literals.put(rule, literal);
        rulesByIndex.put(literal.getIndex(), rule);
    }

    private void requireKnown(SortedSet<RuleSwitch> kept) {
        for (RuleSwitch rule : kept) {
            literal(rule);
        }
    }

    private RuleSwitch ruleAt(int literalIndex) {
        RuleSwitch rule = rulesByIndex.get(literalIndex);
        if (rule == null) {
            throw new IllegalStateException("CP-SAT named literal " + literalIndex + ", which is no rule switch");
        }
        return rule;
    }
}
