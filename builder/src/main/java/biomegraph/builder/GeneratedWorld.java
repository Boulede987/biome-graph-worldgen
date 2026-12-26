package biomegraph.builder;

import java.util.Objects;

import biomegraph.layout.WorldLayout;

/** A player's world: the index of the library world it started from, and how its variety chain went. */
public record GeneratedWorld(WorldLayout layout, int startIndex, int keptSteps, int droppedSteps, long movesMade) {

    public GeneratedWorld {
        Objects.requireNonNull(layout, "layout");
        if (startIndex < 0 || keptSteps < 0 || droppedSteps < 0 || movesMade < 0) {
            throw new IllegalArgumentException("indexes and counts must be >= 0, got start " + startIndex + ", " + keptSteps + " kept, "
                + droppedSteps + " dropped, " + movesMade + " moves");
        }
    }
}
