package biomegraph.builder;

import java.util.SplittableRandom;

/**
 * A random region takes another biome: any other biome when its own has other regions, else the
 * biome of a second random region, which takes this one's in exchange, so no biome disappears.
 */
final class BiomeSwap implements Move {

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        int region = map.randomRegion(random);
        int biome = map.biomeOf(region);
        long before = map.cost();
        if (map.liveRegions(biome) > 1 && random.nextBoolean()) {
            map.setBiome(region, otherBiome(map, biome, random));
            return keepOrUndo(map, before, temperature, random, () -> map.setBiome(region, biome));
        }
        int other = map.randomRegion(random);
        int otherBiome = map.biomeOf(other);
        if (otherBiome == biome) {
            return false;
        }
        map.setBiome(region, otherBiome);
        map.setBiome(other, biome);
        return keepOrUndo(map, before, temperature, random, () -> {
            map.setBiome(region, biome);
            map.setBiome(other, otherBiome);
        });
    }

    /** A biome has more than one region only if the map holds another biome too, so one exists. */
    private static int otherBiome(RegionMap map, int biome, SplittableRandom random) {
        return (biome + 1 + random.nextInt(map.biomeCount() - 1)) % map.biomeCount();
    }

    private static boolean keepOrUndo(RegionMap map, long before, double temperature, SplittableRandom random, Runnable undo) {
        if (Move.accepts(map.cost() - before, temperature, random)) {
            return true;
        }
        undo.run();
        return false;
    }
}
