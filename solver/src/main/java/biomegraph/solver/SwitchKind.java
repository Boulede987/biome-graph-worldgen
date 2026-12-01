package biomegraph.solver;

/** Kinds of graph rule the conflict search can switch off; the order is the report order. */
public enum SwitchKind {
    SIZE_RANGE("size range"),
    FORBIDDEN_PAIR("forbidden pair"),
    REQUIREMENT("requirement"),
    SHAPE("shape"),
    BORDER_LEGALITY("border legality");

    private final String label;

    SwitchKind(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
