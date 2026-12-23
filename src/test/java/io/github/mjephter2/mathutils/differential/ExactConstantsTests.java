package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.parser.ExpressionParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Working out the exact value of an expression with no variables. */
class ExactConstantsTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "7 | 7", "0.1 + 0.2 | 3/10", "1 - 3 | -2", "-(2*3) | -6", "1/3 | 1/3", "2^10 | 1024", "2^-2 | 1/4", "5^0 | 1",
        "sqrt(8)/4 | \u221a2/2", "(1 + sqrt(5))/2 | (1 + \u221a5)/2", "sqrt(2)^2 | 2", "sqrt(0) | 0"})
    void worksOutTheValue(final String text, final String value) {
        assertEquals(value, ExactConstants.of(ExpressionParser.parse(text)).orElseThrow().toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"x", "pi", "x + 1", "1 + x", "-x", "1/0", "0^-1", "2^(1/2)", "2^101", "sqrt(-1)", "sqrt(x)",
        "sin(0)", "sqrt(2) + sqrt(3)"})
    void isEmptyWithoutAnExactValue(final String text) {
        assertEquals(Optional.empty(), ExactConstants.of(ExpressionParser.parse(text)));
    }

    /** A sum of 50,000 terms does not run out of stack. */
    @Test
    void worksOutALongSum() {
        assertEquals("50000", ExactConstants.of(ExpressionParser.parse("1" + " + 1".repeat(49_999))).orElseThrow()
                .toString());
    }
}
