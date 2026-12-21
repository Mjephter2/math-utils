package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.FormulaWriter;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests for antiderivatives of roots of powers of x, such as x^(2/3), alone, times a polynomial,
 * or under one, and for their exact definite integrals.
 */
class RootPowerIntegralTests {

    private static final double TOLERANCE = 1e-9;

    private static String definite(final String text, final long from, final long to) {
        return Functions.parseUnivariate(text).exactIntegral(ExactNumber.of(from), ExactNumber.of(to))
                .map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/3); 0; 8; 12",
            "x^(2/3); 0; 1; 3/5",
            "x^(2/3); -8; 8; 192/5",
            "x^(3/2); 0; 4; 64/5",
            "(2x^2)^(1/3); 0; 4; 12·2^(5/3)/5",
            "x^(1/3) (x - 4); 0; 8; 48/7",
            "3x x^(1/3); 0; 8; 1152/7",
            "x^(-1/3); 1; 8; 9/2",
            "x^(-3/2); 1; 4; 1",
            "(x + 1)/x^(1/3); 1; 8; 231/10",
            "x^(-2/3) (x + 1); 1; 8; 57/4",
            "x^(1/3); 0; 2; 3·2^(1/3)/2"})
    void exactDefiniteIntegrals(final String function, final long from, final long to, final String value) {
        assertEquals(value, definite(function, from, to));
    }

    @ParameterizedTest
    @ValueSource(strings = {"x^(1/3)", "x^(2/3)", "x^(5/3)", "x^(1/3) (x - 4)", "x^(-1/3)", "(x^2 + 3)/x^(2/3)",
            "x^(-2/3) (x + 1)", "-2x^2 x^(4/5)", "(5x^4)^(1/7)"})
    void antiderivativesHaveTheFunctionAsTheirSlope(final String text) {
        final UnivariateFunction f = Functions.parseUnivariate(text);
        final UnivariateFunction antiderivative = f.integral();
        for (final double x : new double[] {-3.5, -1, 0.5, 2, 7.25}) {
            final double h = 1e-6;
            final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
            assertEquals(f.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(f.evaluate(x))), text + " at " + x);
        }
    }

    @Test
    void antiderivativesAreWrittenWithTheRoot() {
        assertEquals("(3*x^2/7 - 3*x)*x^(1/3)", FormulaWriter.text(Functions.parseUnivariate("x^(1/3) (x - 4)").integral()));
        assertEquals("3*x/(2*x^(1/3))", FormulaWriter.text(Functions.parseUnivariate("x^(-1/3)").integral()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"x^2/(x^9)^(1/3)", "(x + 1)^(1/3) x", "1/(x^2 + 1)^(1/3)", "x^2 (x + 1)^(1/3)",
            "x (1/(x + 1)^(1/3))", "x (x/(x^2 + 1)^(1/3))", "sin(x)/x^(1/3)", "x (sin(x)/x^(1/3))",
            "x (1/(x^2 + 1))", "x sin(x)^(1/3)"})
    void otherRootsAndLogarithmicTermsHaveNoAntiderivativeHere(final String text) {
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseUnivariate(text).integral());
    }

    @Test
    void largePowersAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final UnivariateFunction f = Functions.parseUnivariate("x^(99/100) (x^50 + 1)");
            final double value = f.integral().evaluate(1.0) - f.integral().evaluate(0.0);
            assertEquals(1 / (51 + 0.99) + 1 / 1.99, value, TOLERANCE);
        });
    }
}
