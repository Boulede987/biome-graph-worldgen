package biomegraph.builder;

import java.util.Objects;

import biomegraph.layout.WorldLayout;

/** The world a chain ends on, with the steps kept and dropped and the moves spent. */
record ChainResult(WorldLayout layout, int keptSteps, int droppedSteps, long movesMade) {

    ChainResult {
        Objects.requireNonNull(layout, "layout");
        if (keptSteps < 0 || droppedSteps < 0 || movesMade < 0) {
            throw new IllegalArgumentException("counts must be >= 0, got " + keptSteps + " kept, " + droppedSteps + " dropped, " + movesMade + " moves");
        }
    }
}
