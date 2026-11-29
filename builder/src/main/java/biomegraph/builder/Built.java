package biomegraph.builder;

import biomegraph.layout.WorldLayout;

/** A world that passed the validator. */
public record Built(WorldLayout layout, BuildStats stats) implements BuildResult {
}
