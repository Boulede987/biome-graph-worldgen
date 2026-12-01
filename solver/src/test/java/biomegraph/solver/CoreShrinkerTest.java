package biomegraph.solver;

import static biomegraph.graph.TinyGraphs.LAND;
import static biomegraph.graph.TinyGraphs.SEA;
import static biomegraph.graph.TinyGraphs.SHORE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.SortedSet;

import com.google.ortools.sat.CpSolverStatus;

import org.junit.jupiter.api.Test;

import biomegraph.tier1.HexGraph;

class CoreShrinkerTest {

    private static final ImpossibleGraphs.Case CONTACT = ImpossibleGraphs.named("contact");
    private static final SolveStats ONE_TENTH_SECOND = new SolveStats(0.1, 0.1, 1);
    private static final SolverSettings TEN_SECONDS = new SolverSettings(1, 0, 10, 10);
    private static final List<RuleSwitch> THREE_RULES = List.of(
        RuleSwitch.sizeRange(LAND), RuleSwitch.sizeRange(SEA), RuleSwitch.sizeRange(SHORE));

    /** Answers each solve with the next scripted status and records what it was asked. */
    private static final class ScriptedSolver implements RuleSetSolver {

        private final Deque<CpSolverStatus> answers;
        private int calls;

        ScriptedSolver(CpSolverStatus... answers) {
            this.answers = new ArrayDeque<>(List.of(answers));
        }

        @Override
        public SolveResult solve(SortedSet<RuleSwitch> kept, SolverSettings settings) {
            calls++;
            return new SolveResult(answers.removeFirst(), ONE_TENTH_SECOND);
        }
    }

    @Test
    void theFullCatalogueShrinksToTheKnownConflict() {
        HexGraph graph = HexGraph.of(CONTACT.graph());
        RuleCatalog catalog = RuleCatalog.of(graph);
        List<RuleSwitch> everyRule = List.copyOf(catalog.rules());
        CoreShrinker shrinker = new CoreShrinker(new RelaxationSolver(graph, ImpossibleGraphs.RADIUS, catalog));

        Conflict conflict = shrinker.shrink(everyRule, SolverSettings.EDITOR_CHECK, SolveStats.NONE);

        assertEquals(CONTACT.conflict(), conflict.rules());
        assertTrue(conflict.minimal(), "every rule was tested, so the set is minimal");
        assertEquals(everyRule.size(), conflict.stats().solves(), "one solve per rule tested");
    }

    @Test
    void anUndecidedTestKeepsItsRuleAndTheSetIsNotShownMinimal() {
        ScriptedSolver solver = new ScriptedSolver(CpSolverStatus.INFEASIBLE, CpSolverStatus.UNKNOWN, CpSolverStatus.FEASIBLE);

        Conflict conflict = new CoreShrinker(solver).shrink(THREE_RULES, TEN_SECONDS, SolveStats.NONE);

        assertEquals(THREE_RULES.subList(1, 3), conflict.rules(), "first dropped, second undecided, third needed");
        assertFalse(conflict.minimal(), "an undecided test leaves minimality unproven");
        assertEquals(3, solver.calls);
    }

    @Test
    void aSpentBudgetStopsBeforeAnySolve() {
        ScriptedSolver solver = new ScriptedSolver();
        SolveStats spent = new SolveStats(TEN_SECONDS.maxWallSeconds(), 0, 1);

        Conflict conflict = new CoreShrinker(solver).shrink(THREE_RULES, TEN_SECONDS, spent);

        assertEquals(THREE_RULES, conflict.rules());
        assertFalse(conflict.minimal(), "no rule was tested");
        assertEquals(0, solver.calls);
    }

    @Test
    void anUnexpectedStatusNamesTheRuleBeingTested() {
        ScriptedSolver solver = new ScriptedSolver(CpSolverStatus.MODEL_INVALID);

        IllegalStateException failure = assertThrows(IllegalStateException.class,
            () -> new CoreShrinker(solver).shrink(THREE_RULES, TEN_SECONDS, SolveStats.NONE));

        assertTrue(failure.getMessage().contains("MODEL_INVALID") && failure.getMessage().contains(THREE_RULES.get(0).toString()), failure.getMessage());
    }
}
