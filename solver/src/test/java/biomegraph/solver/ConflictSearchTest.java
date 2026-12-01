package biomegraph.solver;

import static biomegraph.builder.BuilderFixtures.CHAIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import biomegraph.tier1.HexGraph;
import biomegraph.tier1.StaticChecker;
import biomegraph.tier1.Violation;
import biomegraph.tier1.RadiusSearch;

class ConflictSearchTest {

    private static final int CHAIN_RADIUS = 5;
    /** Far too little for CP-SAT to decide the CHAIN relaxation. */
    private static final SolverSettings NO_TIME = new SolverSettings(1, 0, 1e-9, 1e-9);

    static List<ImpossibleGraphs.Case> impossibleGraphs() {
        return ImpossibleGraphs.all();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("impossibleGraphs")
    void eachFamilyNamesItsMinimalConflict(ImpossibleGraphs.Case impossible) {
        HexGraph graph = HexGraph.of(impossible.graph());

        ConflictOutcome outcome = new ConflictSearch().search(graph, ImpossibleGraphs.RADIUS, SolverSettings.EDITOR_CHECK);

        Conflict conflict = assertInstanceOf(Conflict.class, outcome);
        assertEquals(impossible.conflict(), conflict.rules());
        assertTrue(conflict.minimal(), "conflict not shown minimal");
        assertTrue(conflict.stats().wallSeconds() < SolverSettings.EDITOR_CHECK.maxWallSeconds(), "over the editor budget: " + conflict.stats());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("impossibleGraphs")
    void tier1VerdictMatchesTheCase(ImpossibleGraphs.Case impossible) {
        // Size checks are not monotone in R (the border ring grows), so judge at the test radius itself.
        List<Violation> violations = new ArrayList<>(StaticChecker.standard().run(impossible.graph()).graphViolations());
        violations.addAll(RadiusSearch.standard(ImpossibleGraphs.RADIUS).violationsAt(HexGraph.of(impossible.graph()), ImpossibleGraphs.RADIUS));

        assertEquals(impossible.failsTier1(), !violations.isEmpty(), "Tier 1 at radius " + ImpossibleGraphs.RADIUS + ": " + violations);
    }

    @Test
    void aGraphThatBuildsGivesNoProof() {
        ConflictOutcome outcome = new ConflictSearch().search(HexGraph.of(CHAIN), CHAIN_RADIUS, SolverSettings.EDITOR_CHECK);

        NoProof noProof = assertInstanceOf(NoProof.class, outcome);
        assertEquals(NoProofReason.FEASIBLE, noProof.reason());
    }

    @Test
    void noTimeToDecideGivesNoProof() {
        ConflictOutcome outcome = new ConflictSearch().search(HexGraph.of(CHAIN), CHAIN_RADIUS, NO_TIME);

        NoProof noProof = assertInstanceOf(NoProof.class, outcome);
        assertEquals(NoProofReason.UNKNOWN, noProof.reason());
    }
}
