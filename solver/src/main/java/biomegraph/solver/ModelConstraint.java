package biomegraph.solver;

/** One family of rules added to the feasibility model. */
public interface ModelConstraint {

    void apply(ModelContext context);
}
