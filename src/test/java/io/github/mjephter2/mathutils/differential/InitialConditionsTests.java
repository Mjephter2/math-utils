package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.ParseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Reading starting values from text. */
class InitialConditionsTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y(0) = 1                            | y(0) = 1",
        "y(0)=1,y'(0)=2                      | y(0) = 1, y'(0) = 2",
        "y'(1/2) = -3; y (1/2) = 0.5         | y(1/2) = 1/2, y'(1/2) = -3",
        "x((1 + 1)/4) = sqrt(3)              | x(1/2) = \u221a3",
        "y(0) = 1, y\u2019(0) = 2, y\"(0) = (1 + 2)*3 | y(0) = 1, y'(0) = 2, y''(0) = 9"})
    void readsTheValuesInOrder(final String text, final String conditions) {
        assertEquals(conditions, InitialConditions.parse(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "``                     | 0  | Expected a starting value such as y(0) = 1",
        "y(0) = 1,              | 9  | Expected a starting value such as y(0) = 1",
        "y = 1                  | 0  | Expected a starting value such as y(0) = 1",
        "y(0) = 1, y'(1) = 2    | 9  | Expected every starting value to be for the same function at the same point",
        "y(0) = 1, x'(0) = 2    | 9  | Expected every starting value to be for the same function at the same point",
        "y(0) = 1, y(0) = 2     | 9  | A starting value is given twice",
        "y(0) = 1, y''(0) = 2   | 0  | The starting value of y' is missing",
        "y(pi) = 1              | 2  | Expected a fraction or a square root",
        "y(0) = 2 + *3          | 11 | Expected a number, a name or '(' but found '*'",
        "y(0) = 1, y'(0) =      | 17 | The expression is empty"})
    void saysWhatIsWrongAndWhere(final String text, final int index, final String problem) {
        final ParseException thrown = assertThrows(ParseException.class, () -> InitialConditions.parse(text));
        assertEquals(problem + " at index " + index + " in \"" + text + "\"", thrown.getMessage());
    }

    @Test
    void checksItsParts() {
        final ExactNumber zero = ExactNumber.ZERO;
        assertThrows(IllegalArgumentException.class, () -> new InitialConditions("y", zero, List.of()));
        assertThrows(NullPointerException.class, () -> new InitialConditions(null, zero, List.of(zero)));
        assertThrows(NullPointerException.class, () -> new InitialConditions("y", null, List.of(zero)));
        assertThrows(NullPointerException.class, () -> new InitialConditions("y", zero, Arrays.asList(zero, null)));
        assertThrows(NullPointerException.class, () -> InitialConditions.parse(null));
    }
}
