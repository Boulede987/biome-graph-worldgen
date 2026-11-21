package biomegraph.io;

import java.util.List;
import java.util.Map;

/**
 * Hand-rolled JSON: objects, arrays, strings, numbers, booleans, null. Core has no dependencies,
 * and the graph schema is too small to justify one. Ported from mineutze-worldgen.
 */
public final class MinimalJson {

    private static final String INDENT = "  ";

    private MinimalJson() {
    }

    /** @return a {@code Map<String,Object>}, {@code List<Object>}, {@code String}, {@code Double}, {@code Boolean} or {@code null}. */
    public static Object parse(String json) {
        MinimalJsonParser parser = new MinimalJsonParser(json);
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.atEnd()) {
            throw new IllegalArgumentException("MinimalJson: trailing content after the top-level value at position " + parser.position());
        }
        return value;
    }

    /** Pretty output for diffable files: a container holding no object is written on one line. */
    public static String write(Object value) {
        StringBuilder out = new StringBuilder();
        writeValue(value, out, 0);
        return out.append('\n').toString();
    }

    private static void writeValue(Object value, StringBuilder out, int depth) {
        if (value instanceof Map<?, ?> map) {
            writeObject(map, out, depth);
        } else if (value instanceof List<?> list) {
            writeArray(list, out, depth);
        } else {
            writeScalar(value, out);
        }
    }

    private static void writeObject(Map<?, ?> map, StringBuilder out, int depth) {
        boolean inline = !holdsObject(map.values());
        out.append('{');
        int index = 0;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            writeField(entry, out, index++, inline, depth + 1);
        }
        endContainer(out, map.isEmpty(), inline, depth, '}');
    }

    private static void writeArray(List<?> list, StringBuilder out, int depth) {
        boolean inline = !holdsObject(list);
        out.append('[');
        for (int index = 0; index < list.size(); index++) {
            writeElement(list.get(index), out, index, inline, depth + 1);
        }
        endContainer(out, list.isEmpty(), inline, depth, ']');
    }

    private static void writeField(Map.Entry<?, ?> entry, StringBuilder out, int index, boolean inline, int depth) {
        startElement(out, index, inline, depth);
        out.append(quote((String) entry.getKey())).append(": ");
        writeValue(entry.getValue(), out, depth);
    }

    private static void writeElement(Object value, StringBuilder out, int index, boolean inline, int depth) {
        startElement(out, index, inline, depth);
        writeValue(value, out, depth);
    }

    private static boolean holdsObject(Iterable<?> values) {
        for (Object value : values) {
            if (value instanceof Map<?, ?> || (value instanceof List<?> list && holdsObject(list))) {
                return true;
            }
        }
        return false;
    }

    private static void startElement(StringBuilder out, int index, boolean inline, int depth) {
        if (index > 0) {
            out.append(inline ? ", " : ",");
        }
        if (!inline) {
            out.append('\n').append(INDENT.repeat(depth));
        }
    }

    private static void endContainer(StringBuilder out, boolean empty, boolean inline, int depth, char closer) {
        if (!inline && !empty) {
            out.append('\n').append(INDENT.repeat(depth));
        }
        out.append(closer);
    }

    private static void writeScalar(Object value, StringBuilder out) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof String text) {
            out.append(quote(text));
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else {
            throw new IllegalArgumentException("MinimalJson: cannot write a " + value.getClass());
        }
    }

    private static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        value.chars().forEach(character -> appendEscaped(out, (char) character));
        return out.append('"').toString();
    }

    private static void appendEscaped(StringBuilder out, char character) {
        switch (character) {
            case '"' -> out.append("\\\"");
            case '\\' -> out.append("\\\\");
            case '\n' -> out.append("\\n");
            case '\r' -> out.append("\\r");
            case '\t' -> out.append("\\t");
            default -> out.append(character);
        }
    }
}
