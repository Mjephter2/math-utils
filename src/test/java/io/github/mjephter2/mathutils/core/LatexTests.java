package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LatexTests {

    @ParameterizedTest
    @CsvSource({"x, x", "speed, \\mathit{speed}", "x1, x_{1}", "x_1, x_{1}", "theta, \\theta",
            "Omega, \\Omega", "theta2, \\theta_{2}", "v_max, v_{max}", "rate_2, \\mathit{rate}_{2}"})
    void variableNames(final String name, final String expected) {
        assertEquals(expected, Latex.variable(name));
    }

    @Test
    void aSubscriptKeepsLaterUnderscoresEscaped() {
        assertEquals("a_{b\\_c}", Latex.variable("a_b_c"));
    }

    @Test
    void aNameOfDigitsKeepsItsFirstDigitAsTheBase() {
        assertEquals("1_{2}", Latex.variable("12"));
    }

    @Test
    void missingVariableNameThrows() {
        assertThrows(IllegalArgumentException.class, () -> Latex.variable(null));
        assertThrows(IllegalArgumentException.class, () -> Latex.variable(""));
    }

    @Test
    void numbersAreWrittenInFull() {
        assertEquals("0.000000000000000000001", Latex.number(1e-21));
        assertEquals("-3", Latex.number(-3));
        assertEquals("0", Latex.number(-0.0));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void nonFiniteNumbersThrow(final double value) {
        assertThrows(IllegalArgumentException.class, () -> Latex.number(value));
    }
}
