package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests for solving f'(x) = 0 and f''(x) = 0 exactly when the derivatives are sums of products
 * and quotients, as the derivatives of products and quotients are: the sums are multiplied out,
 * fractions with a power of x below are written as negative powers, like terms are added, and a
 * power of x or of e that every term shares is taken out.
 */
class SlopeAndBendZerosTests {

    /** {@return the solution of f = 0} */
    private static String zerosOf(final UnivariateFunction function) {
        return GeneralEquation.builder().leftSide(function).rightSide(new ConstantFunction("z", 0)).build().solve().toString();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x)/x; {e}; {e^(3/2)}",
            "ln(x)/x^2; {e^(1/2)}; {e^(5/6)}",
            "x ln(x); {e^(-1)}; ∅",
            "x^2 ln(x); {e^(-1/2)}; {e^(-3/2)}",
            "x^3 ln(x); {e^(-1/3)}; {e^(-5/6)}",
            "ln(x)^2; {1}; {e}",
            "x e^(-x); {1}; {2}",
            "x/e^x; {1}; {2}",
            "e^(-x^2); {0}; {-√2/2, √2/2}",
            "x/(x^2 + 1); {-1, 1}; {-√3, 0, √3}"})
    void slopesAndBendsOfProductsAndQuotients(final String function, final String slopeZeros, final String bendZeros) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        assertEquals(slopeZeros, zerosOf(parsed.derivative()));
        assertEquals(bendZeros, zerosOf(parsed.derivative().derivative()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // a number times a sum, multiplied out: x·(-1 - 2 + 2ln(x))
            "-x - 2*(1 - ln(x))*x; {e^(3/2)}",
            // x shared by both terms
            "2x ln(x) - 3x; {e^(3/2)}",
            "x^2 ln(x) + x^2; {e^(-1)}",
            // like terms added after x is taken out: x·(2ln(x) - 2)
            "x ln(x) + x ln(x) - 2x; {e}",
            "ln(x) + ln(x) - 2; {e}"})
    void sumsWithASharedFactor(final String function, final String expected) {
        assertEquals(expected, zerosOf(Functions.parseUnivariate(function)));
    }

    @Test
    void largeInputsAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // (x^50·ln(x))'' = x^48·(2450ln(x) + 99), and x = 0 is outside the domain
            assertEquals("{e^(-99/2450)}", zerosOf(Functions.parseUnivariate("x^50 ln(x)").derivative().derivative()));
        });
    }
}
