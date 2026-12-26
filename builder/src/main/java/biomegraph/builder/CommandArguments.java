package biomegraph.builder;

import java.nio.file.Files;
import java.nio.file.Path;

/** Argument parsing for the probe commands: every bad value fails with its name and the usage line. */
final class CommandArguments {

    private final String[] arguments;
    private final String usage;

    CommandArguments(String[] arguments, String usage, int required) {
        if (arguments.length < required) {
            throw new IllegalArgumentException(usage);
        }
        this.arguments = arguments.clone();
        this.usage = usage;
    }

    boolean has(int index) {
        return arguments.length > index;
    }

    Path file(int index) {
        Path file = Path.of(arguments[index]);
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("no file " + file + "; " + usage);
        }
        return file;
    }

    Path folder(int index) {
        Path folder = Path.of(arguments[index]);
        if (!Files.isDirectory(folder)) {
            throw new IllegalArgumentException("no folder " + folder + "; " + usage);
        }
        return folder;
    }

    int positiveInt(int index, String name) {
        long value = positiveLong(index, name);
        if (value > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(name + " must be at most " + Integer.MAX_VALUE + ", got " + value + "; " + usage);
        }
        return (int) value;
    }

    double nonNegativeDouble(int index, String name) {
        double value;
        try {
            value = Double.parseDouble(arguments[index]);
        } catch (NumberFormatException notNumber) {
            throw new IllegalArgumentException(name + " must be a number, got '" + arguments[index] + "'; " + usage, notNumber);
        }
        if (!(value >= 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number >= 0, got " + value + "; " + usage);
        }
        return value;
    }

    int count() {
        return arguments.length;
    }

    long positiveLong(int index, String name) {
        long value;
        try {
            value = Long.parseLong(arguments[index]);
        } catch (NumberFormatException notNumber) {
            throw new IllegalArgumentException(name + " must be a whole number, got '" + arguments[index] + "'; " + usage, notNumber);
        }
        if (value < 1) {
            throw new IllegalArgumentException(name + " must be >= 1, got " + value + "; " + usage);
        }
        return value;
    }
}
