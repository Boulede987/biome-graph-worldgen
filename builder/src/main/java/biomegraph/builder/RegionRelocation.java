package biomegraph.builder;

import java.util.List;
import java.util.OptionalInt;
import java.util.SplittableRandom;

/**
 * A random region moves in one step: its hexes go to a neighbouring region, and it reappears as a
 * part of a random host region whose biome it may touch. Lets a biome stuck where every way out
 * costs more than the cooling allows jump to a better spot; the number of regions never changes.
 * The absorbing region is never the host: the host's connectivity is checked on its own hexes, and
 * the moved region may touch the host only through the part that leaves.
 */
final class RegionRelocation implements Move {

    private static final int SMALLEST_HOST = 2;

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        int region = map.randomRegion(random);
        int biome = map.biomeOf(region);
        int host = map.randomRegion(random);
        OptionalInt absorber = randomNeighbourRegion(map, region, random);
        if (absorber.isEmpty() || !canHost(map, host, region, absorber.getAsInt(), biome)) {
            return false;
        }
        List<Integer> hostHexes = map.hexesOf(host);
        int start = hostHexes.get(random.nextInt(hostHexes.size()));
        List<Integer> part = RegionParts.partFrom(map, start, host, RegionParts.partSize(map.sizeRange(biome), map.size(host), random));
        if (!RegionParts.restStaysConnected(map, host, part)) {
            return false;
        }
        List<Integer> movedHexes = map.hexesOf(region);
        long before = map.cost();
        movedHexes.forEach(hex -> map.transfer(hex, absorber.getAsInt()));
        part.forEach(hex -> map.transfer(hex, region));
        if (Move.accepts(map.cost() - before, temperature, random)) {
            return true;
        }
        part.forEach(hex -> map.transfer(hex, host));
        movedHexes.forEach(hex -> map.transfer(hex, region));
        return false;
    }

    private static boolean canHost(RegionMap map, int host, int region, int absorber, int biome) {
        return host != region && absorber != host && map.size(host) >= SMALLEST_HOST && map.allowed(map.biomeOf(host), biome);
    }

    private static OptionalInt randomNeighbourRegion(RegionMap map, int region, SplittableRandom random) {
        List<Integer> neighbours = map.neighbouringRegions(region);
        return neighbours.isEmpty() ? OptionalInt.empty() : OptionalInt.of(neighbours.get(random.nextInt(neighbours.size())));
    }
}
