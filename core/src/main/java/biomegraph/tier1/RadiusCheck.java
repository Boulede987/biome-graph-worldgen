package biomegraph.tier1;

import java.util.List;

/** A static rule that depends on the hexagon radius. */
public interface RadiusCheck {

    List<Violation> check(HexGraph graph, int radius);
}
