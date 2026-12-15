package biomegraph.builder;

import java.util.SplittableRandom;

/** A random hex joins the region of a random neighbour, if its own region stays connected. */
final class HexTransfer implements Move {

    private final RegionConnectivity connectivity;

    HexTransfer(int hexCount) {
        this.connectivity = new RegionConnectivity(hexCount);
    }

    @Override
    public boolean attempt(RegionMap map, SplittableRandom random, double temperature) {
        int hex = random.nextInt(map.hexCount());
        int[] around = map.neighbours(hex);
        if (around.length == 0) {
            return false;
        }
        int from = map.regionAt(hex);
        int to = map.regionAt(around[random.nextInt(around.length)]);
        if (to == from || !connectivity.removable(map, hex)) {
            return false;
        }
        long before = map.cost();
        map.transfer(hex, to);
        if (Move.accepts(map.cost() - before, temperature, random)) {
            return true;
        }
        map.transfer(hex, from);
        return false;
    }
}
