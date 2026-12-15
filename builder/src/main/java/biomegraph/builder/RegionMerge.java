package biomegraph.builder;

import java.util.List;
import java.util.SplittableRandom;

/** A random region whose biome has other regions is absorbed by a random neighbouring region. */
final class RegionMerge implements Move {

    /** The merged region's biome must keep at least one other region. */
    private static final int SMALLEST_MERGEABLE_REGION_COUNT = 2;

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        int region = map.randomRegion(random);
        if (map.liveRegions(map.biomeOf(region)) < SMALLEST_MERGEABLE_REGION_COUNT) {
            return false;
        }
        List<Integer> neighbours = map.neighbouringRegions(region);
        if (neighbours.isEmpty()) {
            return false;
        }
        int absorber = neighbours.get(random.nextInt(neighbours.size()));
        List<Integer> hexes = map.hexesOf(region);
        long before = map.cost();
        hexes.forEach(hex -> map.transfer(hex, absorber));
        if (Move.accepts(map.cost() - before, temperature, random)) {
            return true;
        }
        hexes.forEach(hex -> map.transfer(hex, region));
        return false;
    }
}
