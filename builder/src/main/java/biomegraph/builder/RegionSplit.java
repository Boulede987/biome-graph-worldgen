package biomegraph.builder;

import java.util.List;
import java.util.OptionalInt;
import java.util.SplittableRandom;

/**
 * A connected part of a random region, grown outward from a random hex, becomes a new region of a
 * random biome allowed beside the region's own, if the rest of the region stays connected. The
 * part's size is drawn from the new biome's size range.
 */
final class RegionSplit implements Move {

    private static final int SMALLEST_SPLITTABLE = 2;

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        int start = random.nextInt(map.hexCount());
        int region = map.regionAt(start);
        int size = map.size(region);
        if (size < SMALLEST_SPLITTABLE) {
            return false;
        }
        OptionalInt biome = allowedInside(map, map.biomeOf(region), random);
        if (biome.isEmpty()) {
            return false;
        }
        List<Integer> part = RegionParts.partFrom(map, start, region, RegionParts.partSize(map.sizeRange(biome.getAsInt()), size, random));
        if (!RegionParts.restStaysConnected(map, region, part)) {
            return false;
        }
        long before = map.cost();
        int created = map.addRegion(biome.getAsInt());
        part.forEach(hex -> map.transfer(hex, created));
        if (Move.accepts(map.cost() - before, temperature, random)) {
            return true;
        }
        part.forEach(hex -> map.transfer(hex, region));
        return false;
    }

    private static OptionalInt allowedInside(RegionMap map, int outer, SplittableRandom random) {
        int[] candidates = new int[map.biomeCount()];
        int count = 0;
        for (int biome = 0; biome < map.biomeCount(); biome++) {
            count = addIfAllowed(map, outer, biome, candidates, count);
        }
        return count == 0 ? OptionalInt.empty() : OptionalInt.of(candidates[random.nextInt(count)]);
    }

    private static int addIfAllowed(RegionMap map, int outer, int biome, int[] candidates, int count) {
        if (biome == outer || !map.allowed(outer, biome)) {
            return count;
        }
        candidates[count] = biome;
        return count + 1;
    }
}
