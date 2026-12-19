package biomegraph.builder;

import java.util.List;

/**
 * Per-seed search budget, in moves per hex so it scales with the map: one cooling from a start
 * temperature, then up to a number of short reheats from the best map so far, cycling through the
 * reheat temperatures. Moves, not seconds, so a seed builds the same world on every machine.
 * Values measured on the scratch full-map search (doc/design.md, "Full-map search").
 */
public record BuildSettings(long coolingMovesPerHex, double startTemperature, long reheatMovesPerHex, List<Double> reheatTemperatures, int reheats) {

    /** At this temperature a move that adds one contact (cost 4) is kept about once in 10^35: cooling is over. */
    public static final double END_TEMPERATURE = 0.05;
    /** Warm enough to undo a few contacts around the best map, cold enough not to lose it; cycled so no single heat is relied on. */
    private static final List<Double> REHEAT_TEMPERATURES = List.of(0.5, 0.8, 1.1, 1.4, 1.7);
    /** A move budget no map size can overflow when multiplied by its hex count. */
    private static final long MOST_MOVES_PER_HEX = Long.MAX_VALUE / Integer.MAX_VALUE;

    /** From an open map: a long cooling from 3.0, where most contact moves are still kept, then many reheats; the editor's cap usually stops it first. */
    public static final BuildSettings EDITOR_CHECK = new BuildSettings(20_000, 3.0, 4_000, REHEAT_TEMPERATURES, 1_000);
    /** From a world that was valid before an edit: no cooling from hot, which would undo the world, only reheats from it. */
    public static final BuildSettings EDIT_REPAIR = new BuildSettings(0, END_TEMPERATURE, 2_000, REHEAT_TEMPERATURES, 1_000);
    /**
     * One variety step: like an edit repair, on a far smaller budget, since a step that does not repair
     * quickly is cheaper to drop than to finish (probe 2026-12-16: most kept steps repair in under 2 s at R 40).
     */
    public static final BuildSettings VARIETY_STEP_REPAIR = new BuildSettings(0, END_TEMPERATURE, 200, REHEAT_TEMPERATURES, 10);

    public BuildSettings {
        reheatTemperatures = List.copyOf(reheatTemperatures);
        requireMoves(coolingMovesPerHex, "cooling");
        requireMoves(reheatMovesPerHex, "reheat");
        if (reheats < 0) {
            throw new IllegalArgumentException("reheats must be >= 0, got " + reheats);
        }
        requireTemperature(startTemperature, "start");
        if (reheats > 0 && reheatTemperatures.isEmpty()) {
            throw new IllegalArgumentException("reheats need at least one reheat temperature");
        }
        reheatTemperatures.forEach(temperature -> requireTemperature(temperature, "reheat"));
    }

    static void requireMoves(long movesPerHex, String phase) {
        if (movesPerHex < 0 || movesPerHex > MOST_MOVES_PER_HEX) {
            throw new IllegalArgumentException(phase + " moves per hex must be in 0.." + MOST_MOVES_PER_HEX + ", got " + movesPerHex);
        }
    }

    private static void requireTemperature(double temperature, String phase) {
        if (!Double.isFinite(temperature) || temperature < END_TEMPERATURE) {
            throw new IllegalArgumentException(phase + " temperature must be finite and >= " + END_TEMPERATURE + ", got " + temperature);
        }
    }
}
