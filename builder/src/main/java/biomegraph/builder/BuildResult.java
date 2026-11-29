package biomegraph.builder;

/** One build attempt: a world the validator accepts, or what was left wrong. */
public sealed interface BuildResult permits Built, Failed {

    BuildStats stats();
}
