package biomegraph.builder;

import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;

/**
 * Simulated annealing over a {@link MoveMix}: one cooling, then short reheats that each start from
 * the best map so far and replace it when they end no worse. Stops at zero cost, when the budget
 * runs out, or when asked to stop; the map is left at the best state seen.
 */
final class Annealer {

    /** How often, in moves, the temperature is updated and the stop condition read. */
    private static final int CHECK_EVERY = 1024;

    private final int hexCount;
    private final MoveMix moves;

    Annealer(int hexCount) {
        this.hexCount = hexCount;
        this.moves = new MoveMix(hexCount);
    }

    /** Returns the moves tried. */
    long run(RegionMap map, SplittableRandom random, BuildSettings settings, BooleanSupplier stop) {
        if (map.hexCount() != hexCount) {
            throw new IllegalArgumentException("annealer sized for " + hexCount + " hexes, the map has " + map.hexCount());
        }
        long movesMade = cool(map, random, settings.coolingMovesPerHex() * hexCount, settings.startTemperature(), stop);
        RegionMap.Snapshot best = map.snapshot();
        long bestCost = map.cost();
        for (int reheat = 0; reheat < settings.reheats() && bestCost > 0 && !stop.getAsBoolean(); reheat++) {
            map.restore(best);
            movesMade += cool(map, random, settings.reheatMovesPerHex() * hexCount, reheatTemperature(settings, reheat), stop);
            if (map.cost() <= bestCost) {
                best = map.snapshot();
                bestCost = map.cost();
            }
        }
        if (map.cost() != bestCost) {
            map.restore(best);
        }
        return movesMade;
    }

    private static double reheatTemperature(BuildSettings settings, int reheat) {
        return settings.reheatTemperatures().get(reheat % settings.reheatTemperatures().size());
    }

    /** Geometric cooling from the start temperature down to the end temperature; returns the moves tried. */
    private long cool(RegionMap map, SplittableRandom random, long budget, double startTemperature, BooleanSupplier stop) {
        double temperature = startTemperature;
        long move = 0;
        for (; move < budget && map.cost() > 0; move++) {
            if (move % CHECK_EVERY == 0) {
                if (stop.getAsBoolean()) {
                    return move;
                }
                temperature = temperatureAt(startTemperature, move, budget);
            }
            moves.attempt(map, random, temperature);
        }
        return move;
    }

    /** StrictMath, so a seed gives the same world on every machine. */
    private static double temperatureAt(double startTemperature, long move, long budget) {
        return startTemperature * StrictMath.pow(BuildSettings.END_TEMPERATURE / startTemperature, (double) move / budget);
    }
}
