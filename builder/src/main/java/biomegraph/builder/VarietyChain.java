package biomegraph.builder;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

import biomegraph.layout.LayoutValidator;
import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;
import biomegraph.tier1.HexGraph;

/**
 * Small changes chained on a valid world. Each step is repaired within its move budget and kept
 * only when the repair ends valid, so the world is valid after every step and the chain cannot fail.
 * Steps run while the next one cannot overrun the chain's total; each step is charged one move per
 * hex on top of its repair, so steps that need no repair still use up the total.
 */
final class VarietyChain {

    /** A repair cut short by an interrupt would change the world a seed gives; the chain checks for interrupts itself, between steps. */
    private static final BooleanSupplier NEVER = () -> false;

    private final VarietySettings settings;
    private final List<VarietyStep> steps;
    private final WorldBuilder builder = new WorldBuilder();

    VarietyChain(VarietySettings settings) {
        this(settings, List.of(new RegionSwapStep(settings.swapsPerStep()), new DiscMoveStep(settings.discRadius())));
    }

    VarietyChain(VarietySettings settings, List<VarietyStep> steps) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.steps = List.copyOf(steps);
        if (this.steps.isEmpty()) {
            throw new IllegalArgumentException("a variety chain needs at least one kind of step");
        }
    }

    private record Progress(WorldLayout world, int kept, int dropped, long moves) {

        Progress after(StepOutcome outcome, int hexCount) {
            long spent = moves + outcome.moves() + hexCount;
            return outcome.repaired()
                .map(repaired -> new Progress(repaired, kept + 1, dropped, spent))
                .orElseGet(() -> new Progress(world, kept, dropped + 1, spent));
        }
    }

    private record StepOutcome(Optional<WorldLayout> repaired, long moves) {
    }

    ChainResult run(HexGraph graph, WorldLayout start, SplittableRandom random) {
        requireValid(graph, start);
        int hexCount = start.biomeByCell().size();
        long chainBudget = Math.multiplyExact(settings.chainMovesPerHex(), (long) hexCount);
        long stepBudget = Math.addExact(settings.stepMovesAtMost(hexCount), hexCount);
        Progress progress = new Progress(start, 0, 0, 0);
        while (progress.moves() + stepBudget <= chainBudget) {
            requireNotInterrupted();
            progress = progress.after(attemptStep(graph, progress.world(), random), hexCount);
        }
        return new ChainResult(progress.world(), progress.kept(), progress.dropped(), progress.moves());
    }

    private static void requireValid(HexGraph graph, WorldLayout start) {
        List<LayoutViolation> violations = LayoutValidator.violations(graph, start);
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException("a variety chain starts from a valid world; this one breaks " + violations);
        }
    }

    private static void requireNotInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException("the variety chain was interrupted between steps");
        }
    }

    private StepOutcome attemptStep(HexGraph graph, WorldLayout current, SplittableRandom random) {
        WorldLayout changed = steps.get(random.nextInt(steps.size())).apply(current, random);
        BuildResult result = builder.repair(graph, changed, random.nextLong(), settings.stepRepair(), NEVER);
        Optional<WorldLayout> repaired = result instanceof Built built ? Optional.of(built.layout()) : Optional.empty();
        return new StepOutcome(repaired, result.stats().movesMade());
    }
}
