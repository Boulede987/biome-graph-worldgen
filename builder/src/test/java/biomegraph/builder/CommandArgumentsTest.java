package biomegraph.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CommandArgumentsTest {

    private static final String USAGE = "usage: Tool <scale>...";

    @Test
    void aScaleIsReadAsANumber() {
        assertEquals(0.75, arguments("0.75").nonNegativeDouble(0, "scale"));
        assertEquals(0.0, arguments("0").nonNegativeDouble(0, "scale"));
    }

    @Test
    void aScaleMustBeAFiniteNumberNotNegative() {
        for (String bad : new String[] {"half", "-0.5", "NaN", "Infinity"}) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> arguments(bad).nonNegativeDouble(0, "scale"));
            assertTrue(error.getMessage().startsWith("scale must be") && error.getMessage().endsWith(USAGE), error.getMessage());
        }
    }

    @Test
    void theCountIsEveryArgumentGiven() {
        assertEquals(3, arguments("1", "0.5", "0").count());
    }

    @Test
    void tooFewArgumentsGiveTheUsage() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new CommandArguments(new String[0], USAGE, 1));

        assertEquals(USAGE, error.getMessage());
    }

    private static CommandArguments arguments(String... values) {
        return new CommandArguments(values, USAGE, 1);
    }
}
