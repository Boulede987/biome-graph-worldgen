package biomegraph.io;

import java.nio.file.Path;
import java.util.List;

import biomegraph.layout.LayoutViolation;
import biomegraph.layout.WorldLayout;

/** One saved world and the rules of the current graph it breaks. */
public record SavedWorld(Path file, WorldLayout layout, List<LayoutViolation> violations) {

    public SavedWorld {
        violations = List.copyOf(violations);
    }

    public boolean valid() {
        return violations.isEmpty();
    }
}
