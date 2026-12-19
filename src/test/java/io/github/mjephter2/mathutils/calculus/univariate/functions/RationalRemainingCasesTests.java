package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the parts of {@link RationalFunction} not covered elsewhere: the default function,
 * equality, domains with a one-sided or single-point numerator domain, ranges with turning
 * points between infinite limits, and integrals over a linear denominator that divides the
 * numerator or with a 0 numerator.
 */
public class RationalRemainingCasesTests {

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

    private static RationalFunction ratio(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("f").varName("x")
                .numerator(numerator).denominator(denominator).build();
    }

    private static void assertRange(final Range expected, final Range actual) {
        assertEquals(expected.getLowerBound(), actual.getLowerBound(), DELTA, "lower bound of " + actual);
        assertEquals(expected.getUpperBound(), actual.getUpperBound(), DELTA, "upper bound of " + actual);
        assertEquals(expected.isIncludeLowerBound(), actual.isIncludeLowerBound(), "lower bound included in " + actual);
        assertEquals(expected.isIncludeUpperBound(), actual.isIncludeUpperBound(), "upper bound included in " + actual);
    }

    @Test
    void defaultFunctionIsOneOverX() {
        final UnivariateFunction f = RationalFunction.defaultFunc();

        assertEquals("DefaultRationalFunction", f.getFuncName());
        assertEquals(0.5, f.evaluate(2.0), DELTA);
        assertEquals(-0.25, f.evaluate(-4.0), DELTA);
    }

    @Nested
    class Equality {

        @Test
        void sameNumeratorAndDenominatorAreEqual() {
            assertTrue(ratio(polynomial(1, 0), polynomial(1, 1)).equals(ratio(polynomial(1, 0), polynomial(1, 1))));
        }

        @Test
        void differentNumeratorsAreNotEqual() {
            assertFalse(ratio(polynomial(1, 0), polynomial(1, 1)).equals(ratio(polynomial(2, 0), polynomial(1, 1))));
        }

        @Test
        void differentDenominatorsAreNotEqual() {
            assertFalse(ratio(polynomial(1, 0), polynomial(1, 1)).equals(ratio(polynomial(1, 0), polynomial(1, 2))));
        }

        @Test
        void otherFunctionTypesAreNotEqual() {
            assertFalse(ratio(polynomial(1, 0), polynomial(1)).equals(polynomial(1, 0)));
        }
    }

    @Nested
    class Domain {

        @Test
        void zeroAtTheIncludedUpperEndOfTheNumeratorDomain() {
            // √(-x) / x: √(-x) is defined on (-∞, 0], and x = 0 is removed
            final List<Range> domain = ratio(new SquareRootFunction("r", "x", polynomial(-1, 0)), polynomial(1, 0)).getDomain().getIntervals();

            assertEquals(1, domain.size(), "domain: " + domain);
            assertRange(new Range(Double.NEGATIVE_INFINITY, 0.0, false, false), domain.get(0));
        }

        @Test
        void zeroAtTheIncludedLowerEndOfTheNumeratorDomain() {
            // √x / x: √x is defined on [0, ∞), and x = 0 is removed
            final List<Range> domain = ratio(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0)).getDomain().getIntervals();

            assertEquals(1, domain.size(), "domain: " + domain);
            assertRange(new Range(0.0, Double.POSITIVE_INFINITY, false, false), domain.get(0));
        }

        @Test
        void singlePointNumeratorDomainIsKept() {
            // (√x + √(-x)) / (x - 1): the numerator is only defined at 0, away from the pole at 1
            final ComplexFunction numerator = new ComplexFunction("s", "x", List.of(
                    new CompositeFunction("a", List.of(new SquareRootFunction("r", "x", polynomial(1, 0)))),
                    new CompositeFunction("b", List.of(new SquareRootFunction("r", "x", polynomial(-1, 0))))), false);

            final List<Range> domain = ratio(numerator, polynomial(1, -1)).getDomain().getIntervals();

            assertEquals(1, domain.size(), "domain: " + domain);
            assertRange(Range.singleton(0.0), domain.get(0));
        }
    }

    @Nested
    class RangeBetweenInfiniteLimits {

        @Test
        void turningPointsReachTheirValues() {
            // x² / (x - 1): a maximum of 0 at x = 0 and a minimum of 4 at x = 2
            final List<Range> range = ratio(polynomial(1, 0, 0), polynomial(1, -1)).getRange().getIntervals();

            assertEquals(2, range.size(), "range: " + range);
            assertRange(new Range(Double.NEGATIVE_INFINITY, 0.0, false, true), range.get(0));
            assertRange(new Range(4.0, Double.POSITIVE_INFINITY, true, false), range.get(1));
        }

        @Test
        void negatedTurningPointsReachTheirValues() {
            // -x² / (x - 1): a minimum of 0 at x = 0 and a maximum of -4 at x = 2
            final List<Range> range = ratio(polynomial(-1, 0, 0), polynomial(1, -1)).getRange().getIntervals();

            assertEquals(2, range.size(), "range: " + range);
            assertRange(new Range(Double.NEGATIVE_INFINITY, -4.0, false, true), range.get(0));
            assertRange(new Range(0.0, Double.POSITIVE_INFINITY, true, false), range.get(1));
        }
    }

    @Nested
    class IntegralOverALinearDenominator {

        @Test
        void denominatorDividesTheNumerator() {
            // (x² - 1) / (x - 1) = x + 1, so the integral is x²/2 + x with no log term
            final UnivariateFunction integral = ratio(polynomial(1, 0, -1), polynomial(1, -1)).integral();

            for (final double x : new double[] {-3, -0.5, 0, 2, 5}) {
                assertEquals(x * x / 2 + x, integral.evaluate(x), DELTA, "at x = " + x);
            }
        }

        @Test
        void zeroNumeratorIntegratesToZero() {
            final UnivariateFunction integral = ratio(ConstantFunction.builder().funcName("c").value(0).build(), polynomial(1, -1)).integral();

            for (final double x : new double[] {-3, 0, 2, 5}) {
                assertEquals(0, integral.evaluate(x), DELTA, "at x = " + x);
            }
        }
    }
}
