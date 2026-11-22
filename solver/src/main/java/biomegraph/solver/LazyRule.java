package biomegraph.solver;

/** A rule checked on each solution instead of encoded up front; a violation becomes a cut in the model. */
public interface LazyRule {

    /** Adds a cut to the context's model for every violation in the layout; returns how many were added. */
    int addCuts(ModelContext context, WorldLayout layout);
}
