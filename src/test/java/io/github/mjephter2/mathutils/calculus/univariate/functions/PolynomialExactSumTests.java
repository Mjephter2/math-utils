package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the coefficients of like terms are added as the fractions they stand for, so that a
 * product or a sum of polynomials with fractions keeps coefficients whose fractions can be told.
 */
class PolynomialExactSumTests {

    /** {@return the constant left when constant terms with these values are added} */
    private static double sum(final double... values) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        Arrays.stream(values).forEach(value -> terms.add(new PolynomialTerm(value, "x", 0)));
        return new PolynomialFunction(terms, "p", "x").evaluate(0.0);
    }

    @Test
    void fractionsAreAddedExactly() {
        assertEquals(1.0 / 6, sum(1, -0.5, -1.0 / 3));
        assertEquals(0.3, sum(0.1, 0.2));
        assertEquals(1.0 / 21, sum(1.0 / 3, -2.0 / 7));
    }

    @Test
    void fractionsThatCancelLeaveNoTerm() {
        final PolynomialFunction sum = new PolynomialFunction(List.of(new PolynomialTerm(0.1, "x", 1),
                new PolynomialTerm(0.2, "x", 1), new PolynomialTerm(-0.3, "x", 1)), "p", "x");
        assertTrue(sum.isZeroFunction());
        assertEquals("(-∞, ∞)", Functions.parseEquation("0.1x + 0.2x - 0.3x = 0").solve().toString());
    }

    @Test
    void wholeNumbersAreAddedAsDoubles() {
        assertEquals(5, sum(2, 3));
        assertEquals(1e300, sum(1e300, 1));
    }

    @Test
    void numbersNotKnownExactlyAreAddedAsDoubles() {
        assertEquals(Math.PI + 0.5, sum(Math.PI, 0.5));
        assertEquals(0.5 + Math.E, sum(0.5, Math.E));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(x^2 - 1/2 x - 1/3)(x^2 + x + 1) = 0        | {(3 - √57)/12, (3 + √57)/12}",
        "(x^2 - 1/2*x - 1/3)*(x^2 + x + 1) = 0       | {(3 - √57)/12, (3 + √57)/12}",
        "(x^2 - 1/2)(x^2 + 2/3 x - 1/7) = 0          | {(-7 - 4√7)/21, -√2/2, (-7 + 4√7)/21, √2/2}",
        "(x - 1/3)^2*(x^2 - 1/2) = 0                 | {-√2/2, 1/3 (×2), √2/2}",
        "(x^2 - 1/3)(x^2 + 1/3) + x^2/9 = x^2/9      | {-√3/3, √3/3}",
        "(x/3 + 1/7)^4 = 0                           | {-3/7 (×4)}",
    })
    void typedFactorsWithFractionsGiveExactRoots(final String equation, final String answer) {
        assertEquals(answer, Functions.parseEquation(equation).solve().toString());
    }

    @Test
    void manyFractionsAreAddedQuickly() {
        final double[] thirds = new double[100_000];
        Arrays.fill(thirds, 1.0 / 3);
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> assertEquals(100_000.0 / 3, sum(thirds)));
    }
}
