package biomegraph.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SolverSettingsTest {

    private static final double BUDGET = 10;
    private static final SolverSettings TEN_SECONDS = new SolverSettings(6, 0, BUDGET, BUDGET);
    private static final double TOLERANCE = 1e-9;
    private static final double JUST_UNDER = BUDGET - 0.1;

    @Test
    void eachSolveIsTakenFromTheBudget() {
        SolveStats first = new SolveStats(4, 3, 1);
        SolveStats second = new SolveStats(2, 1, 1);

        SolverSettings remaining = TEN_SECONDS.remainingAfter(first.plus(second));

        assertEquals(BUDGET - first.wallSeconds() - second.wallSeconds(), remaining.maxWallSeconds(), TOLERANCE);
        assertEquals(BUDGET - first.deterministicTime() - second.deterministicTime(), remaining.maxDeterministicTime(), TOLERANCE);
    }

    @Test
    void statsAddUpTheirSolves() {
        SolveStats total = new SolveStats(4, 3, 1).plus(new SolveStats(2, 1, 2));

        assertEquals(3, total.solves());
    }

    @Test
    void eitherBudgetSpentEndsTheSearch() {
        assertFalse(TEN_SECONDS.exhaustedBy(new SolveStats(JUST_UNDER, JUST_UNDER, 1)));
        assertTrue(TEN_SECONDS.exhaustedBy(new SolveStats(BUDGET, 0, 1)));
        assertTrue(TEN_SECONDS.exhaustedBy(new SolveStats(0, BUDGET, 1)));
    }

    @Test
    void askingForTheRestOfASpentBudgetFails() {
        SolveStats spent = new SolveStats(BUDGET, 0, 1);

        IllegalStateException failure = assertThrows(IllegalStateException.class, () -> TEN_SECONDS.remainingAfter(spent));

        assertTrue(failure.getMessage().contains("already spent"), failure.getMessage());
    }

    @Test
    void settingsRejectNoWorkersAndEveryBadBudget() {
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(0, 0, BUDGET, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, 0, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, Double.NaN, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, Double.POSITIVE_INFINITY, BUDGET));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, BUDGET, 0));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, BUDGET, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new SolverSettings(1, 0, BUDGET, Double.POSITIVE_INFINITY));
    }

    @Test
    void statsRejectNegativeOrNonFiniteTimes() {
        assertThrows(IllegalArgumentException.class, () -> new SolveStats(-1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new SolveStats(0, Double.NaN, 1));
        assertThrows(IllegalArgumentException.class, () -> new SolveStats(Double.POSITIVE_INFINITY, 0, 1));
    }
}
