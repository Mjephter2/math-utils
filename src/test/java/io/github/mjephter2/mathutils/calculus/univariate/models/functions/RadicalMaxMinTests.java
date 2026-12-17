package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RadicalFunction#getMaxValue()}, {@link RadicalFunction#getMaxValue(Range)},
 * {@link RadicalFunction#getMinValue()} and {@link RadicalFunction#getMinValue(Range)}: the nth root
 * is increasing, so the extremes are the roots of the body's extremes.
 */
public class RadicalMaxMinTests {

    private static final double DELTA = 1e-12;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static RadicalFunction root(final int rootIndex, final Function body) {
        return RadicalFunction.builder().funcName("r").varName("x").rootIndex(rootIndex).body(body).build();
    }

    private static ExponentialFunction exp(final Function exponent) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(Math.E).exponent(exponent).build();
    }

    @Nested
    class OddRoot {

        @Test
        void negativeValuesOnTheRange() {
            // ∛(x³) on [-2, -1]: the old sampling started from Double.MIN_VALUE (a tiny positive
            // number), so it reported a max above every value
            final RadicalFunction f = root(3, polynomial(1, 0, 0, 0));
            assertEquals(-1, f.getMaxValue(Range.closed(-2, -1)), DELTA);
            assertEquals(-2, f.getMinValue(Range.closed(-2, -1)), DELTA);
        }

        @Test
        void negativeQuadraticBody() {
            // ∛(-x² - 8) on [-1, 2]: body from -12 (x = 2) to -8 (x = 0)
            final RadicalFunction f = root(3, polynomial(-1, 0, -8));
            assertEquals(-2, f.getMaxValue(Range.closed(-1, 2)), DELTA);
            assertEquals(Math.cbrt(-12), f.getMinValue(Range.closed(-1, 2)), DELTA);
        }

        @Test
        void rangeCrossingZero() {
            // ⁵√x on [-32, 1]
            final RadicalFunction f = root(5, polynomial(1, 0));
            assertEquals(1, f.getMaxValue(Range.closed(-32, 1)), DELTA);
            assertEquals(-2, f.getMinValue(Range.closed(-32, 1)), DELTA);
        }

        @Test
        void wholeLine() {
            // ∛(x² - 8) = ∛((x - 2√2)(x + 2√2)): min ∛(-8) = -2 at x = 0, no max
            final RadicalFunction f = root(3, polynomial(1, 0, -8));
            assertEquals(-2, f.getMinValue(), DELTA);
            assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue(), DELTA);
        }

        @Test
        void unboundedRange() {
            // ∛x on (-∞, -8]
            final RadicalFunction f = root(3, polynomial(1, 0));
            assertEquals(-2, f.getMaxValue(Range.atMost(-8)), DELTA);
            assertEquals(Double.NEGATIVE_INFINITY, f.getMinValue(Range.atMost(-8)), DELTA);
        }
    }

    @Nested
    class EvenRoot {

        @Test
        void bodyPositiveOnTheRange() {
            // √(x² + 4) on [-1, 3]: body from 4 (x = 0) to 13 (x = 3)
            final RadicalFunction f = root(2, polynomial(1, 0, 4));
            assertEquals(Math.sqrt(13), f.getMaxValue(Range.closed(-1, 3)), DELTA);
            assertEquals(2, f.getMinValue(Range.closed(-1, 3)), DELTA);
        }

        @Test
        void fourthRoot() {
            // ∜x on [1, 16]
            final RadicalFunction f = root(4, polynomial(1, 0));
            assertEquals(2, f.getMaxValue(Range.closed(1, 16)), DELTA);
            assertEquals(1, f.getMinValue(Range.closed(1, 16)), DELTA);
        }

        @Test
        void rangeReachesOutsideTheDomain() {
            // √(x² - 1) = √((x - 1)(x + 1)) on [0, 2]: undefined on [0, 1), 0 at x = 1, √3 at x = 2
            final RadicalFunction f = root(2, polynomial(1, 0, -1));
            assertEquals(Math.sqrt(3), f.getMaxValue(Range.closed(0, 2)), DELTA);
            assertEquals(0, f.getMinValue(Range.closed(0, 2)), DELTA);
        }

        @Test
        void wholeLineWithNegativeBodyMinimum() {
            // √(4 - x²): max 2 at x = 0; min 0 at x = ±2, where the body changes sign
            final RadicalFunction f = root(2, polynomial(-1, 0, 4));
            assertEquals(2, f.getMaxValue(), DELTA);
            assertEquals(0, f.getMinValue(), DELTA);
        }

        @Test
        void bodyNegativeEverywhereOnTheRangeThrows() {
            // √(x - 5) on [0, 4]: the body is at most -1
            final RadicalFunction f = root(2, polynomial(1, -5));
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(0, 4)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(0, 4)));
        }

        @Test
        void bodyNegativeEverywhereThrows() {
            // √(-x² - 1) is defined nowhere
            final RadicalFunction f = root(2, polynomial(-1, 0, -1));
            assertThrows(ArithmeticException.class, f::getMaxValue);
            assertThrows(ArithmeticException.class, f::getMinValue);
        }

        @Test
        void bodyZeroAtTheEdgeOfTheRange() {
            // √x on [0, 9]
            final RadicalFunction f = root(2, polynomial(1, 0));
            assertEquals(3, f.getMaxValue(Range.closed(0, 9)), DELTA);
            assertEquals(0, f.getMinValue(Range.closed(0, 9)), DELTA);
        }

        @Test
        void nonPolynomialBodyAboveZero() {
            // √(eˣ) on [0, 2]: body from 1 to e². ExponentialFunction samples its own max every
            // 0.01, so the max is only as close as that sampling
            final RadicalFunction f = root(2, exp(polynomial(1, 0)));
            assertEquals(Math.E, f.getMaxValue(Range.closed(0, 2)), 0.03);
            assertEquals(1, f.getMinValue(Range.closed(0, 2)), 1e-9);
        }

        @Test
        void nonPolynomialBodyBelowZeroSomewhereThrows() {
            // √(∛x) on [-8, 8]: the body goes from -2 to 2. It crosses 0, but only a polynomial
            // body is known to be continuous, so the minimum is not assumed to be 0
            final RadicalFunction f = root(2, root(3, polynomial(1, 0)));
            assertEquals(Math.sqrt(2), f.getMaxValue(Range.closed(-8, 8)), DELTA);
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.closed(-8, 8)));
        }
    }
}
