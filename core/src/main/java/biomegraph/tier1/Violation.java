package biomegraph.tier1;

/** One broken static rule: which check found it and what is wrong. */
public record Violation(String check, String message) {

    @Override
    public String toString() {
        return check + ": " + message;
    }
}
