package biomegraph.builder;

import java.util.SplittableRandom;

import biomegraph.layout.WorldLayout;

/**
 * One change to a valid world that may break rules; the chain repairs it or drops it. Returns a new
 * world and leaves the given one as it was; draws only from the given random stream, so a seed
 * gives the same change every time.
 */
interface VarietyStep {

    WorldLayout apply(WorldLayout world, SplittableRandom random);
}
