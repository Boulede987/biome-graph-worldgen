package biomegraph.io;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Recursive-descent reader behind {@link MinimalJson#parse}; one instance per call. */
final class MinimalJsonParser {

    private static final int UNICODE_ESCAPE_DIGITS = 4;
    private static final int HEXADECIMAL = 16;

    private final String json;
    private int position;

    MinimalJsonParser(String json) {
        this.json = json;
    }

    boolean atEnd() {
        return position >= json.length();
    }

    int position() {
        return position;
    }

    void skipWhitespace() {
        while (!atEnd() && Character.isWhitespace(json.charAt(position))) {
            position++;
        }
    }

    Object parseValue() {
        skipWhitespace();
        if (atEnd()) {
            throw new IllegalArgumentException("MinimalJson: unexpected end of input");
        }
        char first = json.charAt(position);
        return switch (first) {
            case '{' -> parseObject();
            case '[' -> parseArray();
            case '"' -> parseString();
            case 't', 'f' -> parseBoolean();
            case 'n' -> parseNull();
            default -> parseNumber();
        };
    }

    private Map<String, Object> parseObject() {
        Map<String, Object> result = new LinkedHashMap<>();
        expect('{');
        parseElements('}', () -> parseObjectEntry(result));
        return result;
    }

    private void parseObjectEntry(Map<String, Object> result) {
        skipWhitespace();
        String key = parseString();
        skipWhitespace();
        expect(':');
        result.put(key, parseValue());
    }

    private List<Object> parseArray() {
        List<Object> result = new ArrayList<>();
        expect('[');
        parseElements(']', () -> result.add(parseValue()));
        return result;
    }

    /** Reads comma-separated elements up to and including {@code closer}. */
    private void parseElements(char closer, Runnable readElement) {
        skipWhitespace();
        if (peek() == closer) {
            position++;
            return;
        }
        boolean more = true;
        while (more) {
            readElement.run();
            more = consumeSeparator(closer);
        }
    }

    /** True after a comma, false after {@code closer}. */
    private boolean consumeSeparator(char closer) {
        skipWhitespace();
        char next = json.charAt(position++);
        if (next == closer) {
            return false;
        }
        if (next != ',') {
            throw new IllegalArgumentException("MinimalJson: expected ',' or '" + closer + "' at position " + (position - 1));
        }
        return true;
    }

    private String parseString() {
        expect('"');
        StringBuilder out = new StringBuilder();
        boolean closed = false;
        while (!closed) {
            closed = parseStringChar(out);
        }
        return out.toString();
    }

    /** Appends one character (escape resolved); true once the closing quote is consumed. */
    private boolean parseStringChar(StringBuilder out) {
        char character = json.charAt(position++);
        if (character == '"') {
            return true;
        }
        if (character == '\\') {
            out.append(parseEscape());
        } else {
            out.append(character);
        }
        return false;
    }

    private char parseEscape() {
        char escaped = json.charAt(position++);
        return switch (escaped) {
            case '"' -> '"';
            case '\\' -> '\\';
            case '/' -> '/';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> unicodeEscape();
            default -> throw new IllegalArgumentException("MinimalJson: unknown escape \\" + escaped + " at position " + (position - 1));
        };
    }

    private char unicodeEscape() {
        char value = (char) Integer.parseInt(json.substring(position, position + UNICODE_ESCAPE_DIGITS), HEXADECIMAL);
        position += UNICODE_ESCAPE_DIGITS;
        return value;
    }

    private Boolean parseBoolean() {
        if (json.startsWith("true", position)) {
            position += 4;
            return Boolean.TRUE;
        }
        if (json.startsWith("false", position)) {
            position += 5;
            return Boolean.FALSE;
        }
        throw new IllegalArgumentException("MinimalJson: expected true/false at position " + position);
    }

    private Object parseNull() {
        if (json.startsWith("null", position)) {
            position += 4;
            return null;
        }
        throw new IllegalArgumentException("MinimalJson: expected null at position " + position);
    }

    private Double parseNumber() {
        int start = position;
        while (!atEnd() && "+-0123456789.eE".indexOf(json.charAt(position)) >= 0) {
            position++;
        }
        if (position == start) {
            throw new IllegalArgumentException("MinimalJson: expected a value at position " + position);
        }
        return Double.parseDouble(json.substring(start, position));
    }

    private char peek() {
        return json.charAt(position);
    }

    private void expect(char expected) {
        char actual = json.charAt(position++);
        if (actual != expected) {
            throw new IllegalArgumentException("MinimalJson: expected '" + expected + "' but found '" + actual + "' at position " + (position - 1));
        }
    }
}
