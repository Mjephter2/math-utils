package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that the zeros of a function in a window are given exactly where they can be, such as the
 * multiples of π for sin x.
 */
class ExactZerosTests {

    /** {@return the exact zeros of the function in [from, to], in order, checked against the function} */
    private static String zeros(final UnivariateFunction function, final double from, final double to) {
        final Map<Double, ExactValue> zeros = function.exactZerosIn(Range.closed(from, to));
        zeros.forEach((x, value) -> {
            assertEquals(x, value.doubleValue(), 0.0);
            assertEquals(0, function.evaluate(x), 1e-9, () -> function + " at " + value);
        });
        return zeros.values().stream().map(Object::toString).collect(Collectors.joining(", ", "{", "}"));
    }

    private static String zeros(final String function, final double from, final double to) {
        return zeros(Functions.parseUnivariate(function), from, to);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // sin, cos, tan and cot of a linear angle
            "sin(x); -4; 7; {-π, 0, π, 2π}",
            "cos(x); -2; 5; {-π/2, π/2, 3π/2}",
            "tan(x); -4; 4; {-π, 0, π}",
            "cot(x); 0; 5; {π/2, 3π/2}",
            "sin(2x); 0; 4; {0, π/2, π}",
            "cos(x/2); 0; 7; {π}",
            "sin(x - 1); 0; 5; {1, π + 1}",
            "sin(-x); 0; 4; {0, π}",
            "sin(x); 1; 3; {}",
            // no exact zeros
            "sec(x); -4; 4; {}",
            "csc(x); -4; 4; {}",
            "sin(x^2); 0; 2; {}",
            "sin(pi x); 0; 2; {}",
            "x^2 - 2; -2; 2; {}",
            // products, sums and quotients
            "x sin(x); -1; 4; {0, π}",
            "2 sin(x); 0; 4; {0, π}",
            "sin(x) cos(x); 0; 3; {0, π/2}",
            "sin(x) + tan(x); 0; 4; {0, π}",
            "sin(x) + 1; 0; 7; {}",
            "sin(x) + cos(x); 0; 4; {}",
            "sin(x)/x; 1; 7; {π, 2π}",
            "sin(x)/(x - pi); 1; 7; {2π}",
            "tan(x) sin(x); 0; 4; {0, π}",
            "sqrt(x) sin(x); -4; 4; {0, π}",
            "sin(sqrt(x)); 0; 4; {}",
            // a part whose domain is not known: every point of the window counts
            "sin(x) sqrt(sin(x)); 0; 4; {0, π}"})
    void zerosAreExactWherePossible(final String function, final double from, final double to, final String expected) {
        assertEquals(expected, zeros(function, from, to));
    }

    @Test
    void theSecondDerivativeOfTanIsZeroAtMultiplesOfPi() {
        assertEquals("{-π, 0, π}", zeros(Functions.parseUnivariate("tan(x)").derivative().derivative(), -4, 4));
    }

    @Test
    void tooManyZerosAreRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> Functions.parseUnivariate("sin(1000000x)").exactZerosIn(Range.closed(0, 1)));
    }

    @Test
    void manyZerosAreGivenQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final Map<Double, ExactValue> zeros = Functions.parseUnivariate("x sin(x)").exactZerosIn(Range.closed(-3000, 3000));
            // 0 and ±kπ for k = 1..954
            assertEquals(1909, zeros.size());
            assertEquals("954π", zeros.get(954 * Math.PI).toString());
        });
    }
}
