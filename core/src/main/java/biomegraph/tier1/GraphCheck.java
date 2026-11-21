package biomegraph.tier1;

import java.util.List;

/** A static rule that holds or fails whatever the map size. */
public interface GraphCheck {

    List<Violation> check(HexGraph graph);
}
