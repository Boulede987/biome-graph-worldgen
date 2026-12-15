package biomegraph.builder;

import java.util.SplittableRandom;

/** One kind of random change to a map: tried, kept if the annealing rule accepts its cost change, undone otherwise. */
interface Move {

    /** True when a change was made and kept. */
    boolean attempt(RegionMap map, SplittableRandom random, double temperature);

    /**
     * Metropolis rule: always keep a change that does not raise the cost, else with chance
     * exp(-rise / temperature). StrictMath, so a seed gives the same world on every machine.
     */
    static boolean accepts(long costChange, double temperature, SplittableRandom random) {
        return costChange <= 0 || random.nextDouble() < StrictMath.exp(-costChange / temperature);
    }
}
