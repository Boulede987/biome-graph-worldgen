package biomegraph.layout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexLattice;

/**
 * Random worlds with one connected region per biome: each biome starts at a random cell and the
 * regions take turns claiming a random unclaimed cell on their edge until the map is full. No graph
 * is involved; {@link WitnessGraphs} derives one the world satisfies.
 */
public final class RandomLayouts {

    /** Vanilla overworld biome names, so derived graphs read like real ones. */
    public static final List<String> VANILLA_NAMES = List.of(
        "badlands", "bamboo_jungle", "beach", "birch_forest", "cherry_grove", "cold_ocean", "dark_forest", "deep_cold_ocean",
        "deep_frozen_ocean", "deep_lukewarm_ocean", "deep_ocean", "desert", "eroded_badlands", "flower_forest", "forest",
        "frozen_ocean", "frozen_peaks", "grove", "ice_spikes", "jagged_peaks", "jungle", "lukewarm_ocean", "mangrove_swamp",
        "meadow", "mushroom_fields", "ocean", "old_growth_birch_forest", "old_growth_pine_taiga", "old_growth_spruce_taiga",
        "plains", "savanna", "savanna_plateau", "snowy_beach", "snowy_plains", "snowy_slopes", "snowy_taiga", "sparse_jungle",
        "stony_peaks", "stony_shore", "sunflower_plains", "swamp", "taiga", "warm_ocean", "windswept_forest",
        "windswept_gravelly_hills", "windswept_hills", "windswept_savanna", "wooded_badlands");

    private static final int UNCLAIMED = -1;
    private static final String NAMESPACE = "minecraft";

    private final HexLattice lattice;
    private final SplittableRandom random;
    private final int[] owner;
    private final List<List<Integer>> frontiers = new ArrayList<>();

    private RandomLayouts(HexLattice lattice, SplittableRandom random) {
        this.lattice = lattice;
        this.random = random;
        this.owner = new int[lattice.cellCount()];
        Arrays.fill(owner, UNCLAIMED);
    }

    public static WorldLayout grow(int radius, int biomeCount, long seed) {
        HexLattice lattice = HexLattice.of(radius);
        if (biomeCount < 1 || biomeCount > VANILLA_NAMES.size() || biomeCount > lattice.cellCount()) {
            throw new IllegalArgumentException("biome count must be in 1.." + Math.min(VANILLA_NAMES.size(), lattice.cellCount()) + ", got " + biomeCount);
        }
        RandomLayouts layouts = new RandomLayouts(lattice, new SplittableRandom(seed));
        layouts.seed(biomeCount);
        layouts.fill();
        return layouts.toLayout();
    }

    private void seed(int biomeCount) {
        for (int region = 0; region < biomeCount; region++) {
            frontiers.add(new ArrayList<>());
            int cell = random.nextInt(lattice.cellCount());
            while (owner[cell] != UNCLAIMED) {
                cell = random.nextInt(lattice.cellCount());
            }
            claim(cell, region);
        }
    }

    private void fill() {
        List<Integer> growing = new ArrayList<>();
        for (int region = 0; region < frontiers.size(); region++) {
            growing.add(region);
        }
        while (!growing.isEmpty()) {
            int pick = random.nextInt(growing.size());
            if (!growOnce(growing.get(pick))) {
                growing.remove(pick);
            }
        }
    }

    /** Claims one random unclaimed edge cell for the region; false once its edge has none left. */
    private boolean growOnce(int region) {
        List<Integer> frontier = frontiers.get(region);
        while (!frontier.isEmpty()) {
            int cell = takeRandom(frontier);
            if (owner[cell] == UNCLAIMED) {
                claim(cell, region);
                return true;
            }
        }
        return false;
    }

    private int takeRandom(List<Integer> frontier) {
        int index = random.nextInt(frontier.size());
        int cell = frontier.get(index);
        frontier.set(index, frontier.get(frontier.size() - 1));
        frontier.remove(frontier.size() - 1);
        return cell;
    }

    private void claim(int cell, int region) {
        owner[cell] = region;
        for (int neighbour : lattice.neighbours(cell)) {
            if (owner[neighbour] == UNCLAIMED) {
                frontiers.get(region).add(neighbour);
            }
        }
    }

    private WorldLayout toLayout() {
        List<BiomeId> biomes = new ArrayList<>();
        for (int region : owner) {
            biomes.add(new BiomeId(NAMESPACE, VANILLA_NAMES.get(region)));
        }
        return new WorldLayout(lattice.radius(), biomes);
    }
}
