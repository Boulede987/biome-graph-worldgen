package biomegraph.graph;

/** A graph file or graph model breaks a rule; the message names the offending subject and field. */
public final class GraphRuleException extends RuntimeException {

    public GraphRuleException(String subject, String field, String problem) {
        super(subject + ", field " + field + ": " + problem);
    }
}
