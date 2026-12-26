package biomegraph.warp;

/**
 * A jittered hex's boundary, closed (the last point joins the first). The ring of border hexes around
 * the map has cell {@link #BORDER}: border points read their rim hex by direction.
 */
record HexOutline(int cell, double[] blockX, double[] blockZ) {

    static final int BORDER = -1;

    boolean insideMap() {
        return cell != BORDER;
    }
}
