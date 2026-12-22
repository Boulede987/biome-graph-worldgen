package biomegraph.io;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

import biomegraph.graph.GraphRuleException;

/** Typed access to one JSON object's fields; every failure names {@code subject} and the field. */
final class JsonFields {

    private static final String NO_PREFIX = "";

    private final String subject;
    private final String fieldPrefix;
    private final Map<String, Object> fields;

    private JsonFields(String subject, String fieldPrefix, Map<String, Object> fields) {
        this.subject = subject;
        this.fieldPrefix = fieldPrefix;
        this.fields = fields;
    }

    static JsonFields of(String subject, String field, Object value, Set<String> allowedKeys) {
        return nested(subject, field, NO_PREFIX, value, allowedKeys);
    }

    @SuppressWarnings("unchecked")
    private static JsonFields nested(String subject, String field, String fieldPrefix, Object value, Set<String> allowedKeys) {
        if (!(value instanceof Map<?, ?>)) {
            throw new GraphRuleException(subject, field, "must be a JSON object");
        }
        JsonFields object = new JsonFields(subject, fieldPrefix, (Map<String, Object>) value);
        object.rejectUnknownKeys(allowedKeys);
        return object;
    }

    String subject() {
        return subject;
    }

    Object value(String field) {
        if (!fields.containsKey(field)) {
            throw failure(field, "is missing");
        }
        return fields.get(field);
    }

    boolean has(String field) {
        return fields.containsKey(field);
    }

    String string(String field) {
        if (!(value(field) instanceof String text)) {
            throw failure(field, "must be a string");
        }
        return text;
    }

    double number(String field) {
        if (!(value(field) instanceof Double number)) {
            throw failure(field, "must be a number");
        }
        return number;
    }

    int integer(String field) {
        double number = number(field);
        if (number != Math.rint(number) || Math.abs(number) > Integer.MAX_VALUE) {
            throw failure(field, "must be a whole number, got " + number);
        }
        return (int) number;
    }

    OptionalInt optionalInteger(String field) {
        return has(field) ? OptionalInt.of(integer(field)) : OptionalInt.empty();
    }

    boolean optionalBoolean(String field, boolean absent) {
        if (!has(field)) {
            return absent;
        }
        if (!(value(field) instanceof Boolean flag)) {
            throw failure(field, "must be true or false");
        }
        return flag;
    }

    List<?> list(String field) {
        if (!(value(field) instanceof List<?> list)) {
            throw failure(field, "must be a JSON array");
        }
        return list;
    }

    Optional<List<?>> optionalList(String field) {
        return has(field) ? Optional.of(list(field)) : Optional.empty();
    }

    JsonFields object(String field, Set<String> allowedKeys) {
        return nested(subject, path(field), path(field) + ".", value(field), allowedKeys);
    }

    private String path(String field) {
        return fieldPrefix + field;
    }

    private GraphRuleException failure(String field, String problem) {
        return new GraphRuleException(subject, path(field), problem);
    }

    /** Runs a model constructor, reporting its rejection against {@code field}. */
    <T> T build(String field, Supplier<T> constructor) {
        try {
            return constructor.get();
        } catch (IllegalArgumentException rejection) {
            throw failure(field, rejection.getMessage());
        }
    }

    private void rejectUnknownKeys(Set<String> allowedKeys) {
        fields.keySet().stream()
            .filter(key -> !allowedKeys.contains(key))
            .findFirst()
            .ifPresent(key -> {
                throw failure(key, "is not a known field; allowed: " + new TreeSet<>(allowedKeys));
            });
    }
}
