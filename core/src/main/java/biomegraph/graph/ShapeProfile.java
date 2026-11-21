package biomegraph.graph;

/** How a region's outline is bounded; see doc/design.md "Shape constraints". */
public sealed interface ShapeProfile permits CompactShape, ElongatedShape {

    double MINIMUM_RATIO = 1.0;
}
