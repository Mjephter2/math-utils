package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests for sums whose terms have a root of a power of x, such as ∛x or ∛(x²), as a factor,
 * counted as x^(m/n): the lowest power of x is taken out, so slopes, bends and ranges of functions
 * such as ∛x·(x - 4) and x^(2/3) - x are exact.
 */
class CubeRootPowersTests {

    private static String zerosOf(final UnivariateFunction function) {
        return GeneralEquation.builder().leftSide(function).rightSide(new ConstantFunction("z", 0)).build().solve().toString();
    }

    private static String rangeOf(final String text) {
        final UnivariateFunction function = Functions.parseUnivariate(text);
        return function.getRange().toString(function.exactRangeValues());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/3) (x - 4); {1}; {-2}",
            "x^(2/3) (x - 5); {2}; {-1}",
            "x^(2/3) - x; {8/27}; ∅",
            "x^(1/3) - x; {-√3/9, √3/9}; ∅",
            "x^(4/3) - 4x; {27}; ∅",
            "x^(5/3) - 5x; {-3√3, 3√3}; ∅",
            "x - 3x^(1/3); {-1, 1}; ∅",
            "x^(1/3) x^(1/3) - x; {8/27}; ∅",
            "x^(1/3) x^(1/2) - x; {15625/46656}; ∅",
            "x^(1/3) ln(x); {e^(-3)}; {e^(-3/2)}",
            "x^(1/3); ∅; ∅"})
    void slopesAndBends(final String function, final String slopeZeros, final String bendZeros) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        assertEquals(slopeZeros, zerosOf(parsed.derivative()));
        assertEquals(bendZeros, zerosOf(parsed.derivative().derivative()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/3) (x - 4); [-3, ∞)",
            "x^(4/3) - 4x; [-27, ∞)",
            "x^(2/3) - x; (-∞, ∞)",
            "x^(1/3) x^(1/2) - x; (-∞, 3125/46656]",
            "x^(1/3) ln(x); [-3e^(-1), ∞)",
            "x^(2/3) ln(x); [-3e^(-1)/2, ∞)",
            "(x^2 - 2)^(1/3); [-2^(1/3), ∞)",
            "(x^2 - 8)^(1/3); [-2, ∞)",
            "(x^2 + 16)^(1/4); [2, ∞)"})
    void ranges(final String function, final String range) {
        assertEquals(range, rangeOf(function));
    }

    @Test
    void coefficientsThatSumToAFractionAreReadAsIt() {
        // f'' of x^(2/3)·(x - 5) comes to (10/9)x + 10/9 after the power of x is taken out
        final UnivariateFunction bends = Functions.parseUnivariate("x^(2/3) (x - 5)").derivative().derivative();
        assertEquals("{-1}", zerosOf(bends));
        // a coefficient far from any simple fraction is kept as it is
        final double root = GeneralEquation.builder().leftSide(Functions.parseUnivariate("x^(1/3) (x - pi)"))
                .rightSide(new ConstantFunction("z", 0)).build().solve().roots().keySet().stream()
                .filter(x -> x > 0).findFirst().orElseThrow();
        assertEquals(Math.PI, root, 1e-12);
    }

    @Test
    void rootsOfOtherBodiesAreNotTakenOut() {
        final UnivariateFunction slope = Functions.parseUnivariate("(2x)^(1/3) - x").derivative();
        assertThrows(UnsupportedOperationException.class, () -> zerosOf(slope));
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x x^(1/3) = 16").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x x^(3/2) = 4").solve());
    }

    @Test
    void largeRootsAndPowersAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // x^(99/100) - x has its slope 0 where x^(1/100) = 99/100, at (99/100)^100
            final EquationSolution slopeZeros = GeneralEquation.builder()
                    .leftSide(Functions.parseUnivariate("x^(99/100) - x").derivative())
                    .rightSide(new ConstantFunction("z", 0)).build().solve();
            assertEquals(Math.pow(0.99, 100), slopeZeros.roots().keySet().iterator().next(), 1e-12);
            assertEquals("[0, ∞)", rangeOf("x^(98/99)"));
        });
    }
}
