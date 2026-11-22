package biomegraph.solver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.Literal;

/** One assumption literal per user rule; the solver's infeasibility core maps back to rules. */
public final class RuleSwitches {

    private final CpModel model;
    private final Map<RuleSwitch, BoolVar> literals = new TreeMap<>();
    private final Map<Integer, RuleSwitch> rulesByIndex = new HashMap<>();

    RuleSwitches(CpModel model) {
        this.model = model;
    }

    public Literal literal(RuleSwitch rule) {
        return literals.computeIfAbsent(rule, this::newSwitch);
    }

    Literal[] all() {
        return literals.values().toArray(Literal[]::new);
    }

    /** Rules behind the solver's literal indices, sorted; an empty core means the fixed structure alone conflicts. */
    List<RuleSwitch> rulesOf(List<Integer> literalIndices) {
        List<RuleSwitch> rules = literalIndices.stream().map(rulesByIndex::get).sorted().toList();
        return rules.isEmpty() ? List.of(new RuleSwitch(RuleKind.STRUCTURE, "depth from the border, presence or one region per biome")) : rules;
    }

    private BoolVar newSwitch(RuleSwitch rule) {
        BoolVar literal = model.newBoolVar(rule.toString());
        rulesByIndex.put(literal.getIndex(), rule);
        return literal;
    }
}
