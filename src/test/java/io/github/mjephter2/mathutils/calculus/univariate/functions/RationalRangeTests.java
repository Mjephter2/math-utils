package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.TestRanges;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link RationalFunction#getRange()}: the exact values of p / q for polynomial and
 * constant numerators and denominators.
 */
public class RationalRangeTests {

    private static final double DELTA = 1e-9;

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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static RationalFunction quotient(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("f").varName("x")
                .numerator(numerator).denominator(denominator).build();
    }

    private static void assertRanges(final List<Range> expected, final UnivariateFunction f) {
        final List<Range> actual = f.getRange().getIntervals();
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower bound included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper bound included in " + actual);
        }
    }

    @Nested
    class Poles {

        @Test
        void oneOverX() {
            // 1/x takes every value except 0
            assertRanges(TestRanges.allExcept(0.0), quotient(constant(1), polynomial(1, 0)));
        }

        @Test
        void oneOverXSquared() {
            // 1/x² runs to +∞ on both sides of 0 and down to 0 at ±∞
            assertRanges(List.of(Range.greaterThan(0)), quotient(constant(1), polynomial(1, 0, 0)));
        }

        @Test
        void oneOverXCubedShifted() {
            // 1/(x - 1)³ = 1/(x³ - 3x² + 3x - 1): -∞ left of 1, +∞ right of it, never 0
            assertRanges(TestRanges.allExcept(0.0), quotient(constant(1), polynomial(1, -3, 3, -1)));
        }

        @Test
        void evenPoleShifted() {
            // 1/(x - 1)² = 1/(x² - 2x + 1)
            assertRanges(List.of(Range.greaterThan(0)), quotient(constant(1), polynomial(1, -2, 1)));
        }

        @Test
        void mobiusTransformation() {
            // (x - 1)/(x + 1) tends to 1 at ±∞ and never reaches it
            assertRanges(TestRanges.allExcept(1.0), quotient(polynomial(1, -1), polynomial(1, 1)));
        }

        @Test
        void turningPointsOnBothSidesOfAPole() {
            // (x² + 1)/x: at most -2 (at x = -1) on the left, at least 2 (at x = 1) on the right
            assertRanges(List.of(Range.atMost(-2), Range.atLeast(2)), quotient(polynomial(1, 0, 1), polynomial(1, 0)));
        }

        @Test
        void slantAsymptote() {
            // x²/(x - 1): at most 0 (at x = 0) left of 1, at least 4 (at x = 2) right of it
            assertRanges(List.of(Range.atMost(0), Range.atLeast(4)), quotient(polynomial(1, 0, 0), polynomial(1, -1)));
        }

        @Test
        void twoPoles() {
            // 1/(x(x - 2)) = 1/(x² - 2x): (0, ∞) outside [0, 2], at most -1 (at x = 1) between the poles
            assertRanges(List.of(Range.atMost(-1), Range.greaterThan(0)), quotient(constant(1), polynomial(1, -2, 0)));
        }

        @Test
        void negativeNumerator() {
            // -1/x² is always negative
            assertRanges(List.of(Range.lessThan(0)), quotient(constant(-1), polynomial(1, 0, 0)));
        }
    }

    @Nested
    class NoPoles {

        @Test
        void bellCurve() {
            // 1/(x² + 1): 1 at x = 0, down towards 0 at ±∞
            assertRanges(List.of(Range.openClosed(0, 1)), quotient(constant(1), polynomial(1, 0, 1)));
        }

        @Test
        void risesTowardsOne() {
            // x²/(x² + 1): 0 at x = 0, up towards 1 at ±∞
            assertRanges(List.of(Range.closedOpen(0, 1)), quotient(polynomial(1, 0, 0), polynomial(1, 0, 1)));
        }

        @Test
        void bothExtremesReached() {
            // x/(x² + 1): -1/2 at x = -1 and 1/2 at x = 1
            assertRanges(List.of(Range.closed(-0.5, 0.5)), quotient(polynomial(1, 0), polynomial(1, 0, 1)));
        }

        @Test
        void constantDenominator() {
            // (x² - 4)/2: at least -2
            assertRanges(List.of(Range.atLeast(-2)), quotient(polynomial(1, 0, -4), constant(2)));
        }

        @Test
        void constantOverConstant() {
            assertRanges(List.of(Range.singleton(1.5)), quotient(constant(3), constant(2)));
        }

        @Test
        void zeroNumerator() {
            // 0/(x + 1) is 0 wherever it is defined
            assertRanges(List.of(Range.singleton(0.0)), quotient(constant(0), polynomial(1, 1)));
        }
    }

    @Nested
    class Holes {

        @Test
        void holeLeavesItsValueOut() {
            // (x² - 1)/(x - 1) = x + 1 for x ≠ 1, so 2 is never reached
            assertRanges(TestRanges.allExcept(2.0), quotient(polynomial(1, 0, -1), polynomial(1, -1)));
        }

        @Test
        void holeAtAZeroOfTheReducedFraction() {
            // x²/x = x for x ≠ 0, so 0 is never reached
            assertRanges(TestRanges.allExcept(0.0), quotient(polynomial(1, 0, 0), polynomial(1, 0)));
        }

        @Test
        void constantWithAHole() {
            // (2x + 2)/(x + 1) = 2 for x ≠ -1
            assertRanges(List.of(Range.singleton(2.0)), quotient(polynomial(2, 2), polynomial(1, 1)));
        }

        @Test
        void holeAndPole() {
            // (x - 1)/((x - 1)(x + 1)) = (x - 1)/(x² - 1) = 1/(x + 1) for x ≠ 1: never 0, and never 1/2
            assertRanges(List.of(Range.lessThan(0), Range.open(0, 0.5), Range.greaterThan(0.5)),
                    quotient(polynomial(1, -1), polynomial(1, 0, -1)));
        }
    }

    @Nested
    class Unsupported {

        @Test
        void zeroDenominatorHasNoValues() {
            assertRanges(List.of(), quotient(constant(1), constant(0)));
            assertRanges(List.of(), quotient(polynomial(1, 0), polynomial(0)));
        }

        @Test
        void nonPolynomialNumeratorUsesItsTurningPoints() {
            // ln x / x: (-∞, 1/e], from the turning point at x = e
            final UnivariateFunction lnX = new NaturalLogFunction("l", "x", polynomial(1, 0));
            assertEquals(RealSet.of(new Range(Double.NEGATIVE_INFINITY, Math.exp(-1), false, true)),
                    quotient(lnX, polynomial(1, 0)).getRange());
        }

        @Test
        void nonPolynomialDenominatorUsesItsTurningPoints() {
            // x / ln x: below 0 on (0, 1), and [e, ∞) on (1, ∞) from the turning point at x = e
            final UnivariateFunction lnX = new NaturalLogFunction("l", "x", polynomial(1, 0));
            final RealSet range = quotient(polynomial(1, 0), lnX).getRange();
            assertEquals(2, range.getIntervals().size());
            assertEquals(new Range(Double.NEGATIVE_INFINITY, 0, false, false), range.getIntervals().get(0));
            assertEquals(Math.E, range.getIntervals().get(1).getLowerBound(), 1e-12);
            assertTrue(range.getIntervals().get(1).isIncludeLowerBound());
        }

        @Test
        void slopeWithoutSolvableZerosThrows() {
            // 1 / ln x
            final UnivariateFunction lnX = new NaturalLogFunction("l", "x", polynomial(1, 0));
            assertThrows(UnsupportedOperationException.class, () -> quotient(polynomial(1), lnX).getRange());
            assertThrows(UnsupportedOperationException.class, () -> quotient(polynomial(1), lnX).exactRangeValues());
        }
    }
}
