package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests for sums whose terms have √x as a factor, counted as x^(1/2): the lowest power of x, in
 * halves, is taken out, so slopes and bends of functions such as √x·ln(x) and ln(x)/√x, and their
 * ranges, are exact.
 */
class SquareRootPowersTests {

    private static String zerosOf(final UnivariateFunction function) {
        return GeneralEquation.builder().leftSide(function).rightSide(new ConstantFunction("z", 0)).build().solve().toString();
    }

    private static String rangeOf(final String text) {
        final UnivariateFunction function = Functions.parseUnivariate(text);
        return function.getRange().toString(function.exactRangeValues());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sqrt(x) ln(x); {e^(-2)}; {1}",
            "ln(x)/sqrt(x); {e^2}; {e^(8/3)}",
            "x^2 sqrt(x) ln(x); {e^(-2/5)}; {e^(-16/15)}",
            "2sqrt(x) - ln(x); {1}; {4}",
            "sqrt(x) - x; {1/4}; ∅",
            "x - 2sqrt(x); {1}; ∅",
            "x sqrt(x); ∅; ∅"})
    void slopesAndBends(final String function, final String slopeZeros, final String bendZeros) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        assertEquals(slopeZeros, zerosOf(parsed.derivative()));
        assertEquals(bendZeros, zerosOf(parsed.derivative().derivative()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sqrt(x) ln(x); [-2e^(-1), ∞)",
            "ln(x)/sqrt(x); (-∞, 2e^(-1)]",
            "x^2 sqrt(x) ln(x); [-2e^(-1)/5, ∞)",
            "2sqrt(x) - ln(x); [2, ∞)",
            "sqrt(x) - x; (-∞, 1/4]",
            "x - 2sqrt(x); [-1, ∞)",
            "x sqrt(x); [0, ∞)",
            "x/sqrt(x); (0, ∞)",
            "sqrt(x) + 1/x; [3·2^(-2/3), ∞)",
            "sqrt(x) + 2/x^2; [10·2^(-12/5), ∞)"})
    void exactRanges(final String function, final String expected) {
        assertEquals(expected, rangeOf(function));
    }

    @Test
    void rootTimesAPowerOfX() {
        // √x·(x - 1) + √x·x is √x·(2x - 1)
        assertEquals("{0, 1/2}", zerosOf(Functions.parseUnivariate("sqrt(x) (x - 1) + sqrt(x) x")));
        // √x·√x·ln(x) - x is x·(ln(x) - 1)
        assertEquals("{e}", zerosOf(Functions.parseUnivariate("sqrt(x) sqrt(x) ln(x) - x")));
    }

    @Test
    void rootsOfOtherBodiesAreNotTakenOut() {
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("sqrt(4x) ln(x) + sqrt(4x)").derivative()));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("sqrt(x + 1) ln(x) - x")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("sqrt(x^3) ln(x) - x")));
    }

    @Test
    void aRootLeftWithANumberIsIsolated() {
        assertEquals("{1/4}", zerosOf(Functions.parseUnivariate("sqrt(x) - 1/2")));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x sqrt(x) - 2; {2^(2/3)}",
            "0.5x sqrt(x) - 1; {2^(2/3)}",
            "x^2 sqrt(x) - 3; {3^(2/5)}",
            "2 - x sqrt(x); {2^(2/3)}",
            "x sqrt(x) + 2; ∅"})
    void aPowerOfXTimesARootEqualToANumberIsSquared(final String function, final String expected) {
        assertEquals(expected, zerosOf(Functions.parseUnivariate(function)));
    }

    @Test
    void otherProductsEqualToANumberAreNotSquared() {
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("(x^2 + 1) sqrt(x) - 2")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("x sqrt(x + 1) - 2")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("x sin(x) - 2")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("ln(x) sqrt(x) - 2")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("sqrt(x + 1) sqrt(x) - 2")));
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(Functions.parseUnivariate("x sin(x) ln(x) - 2")));
        // (x² + 1)·√x = 2: the polynomial in front has more than one term
        final CompositeFunction product = new CompositeFunction("f", List.of(Functions.parseUnivariate("x^2 + 1"),
                new SquareRootFunction("r", "x", Functions.parseUnivariate("x"))));
        assertThrows(UnsupportedOperationException.class,
                () -> GeneralEquation.builder().leftSide(product).rightSide(new ConstantFunction("c", 2)).build().solve());
    }

    @Test
    void largeInputsAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // (x^40·√x·ln(x))' = x^39·√x·((81/2)ln(x) + 1)
            assertEquals("{e^(-2/81)}", zerosOf(Functions.parseUnivariate("x^40 sqrt(x) ln(x)").derivative()));
        });
    }
}
