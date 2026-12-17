package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the highest and lowest values of exponential functions (over the whole domain from
 * the range, over a range numerically), range bounds that overflow or underflow a double, the
 * default exponential function and equality.
 */
public class ExponentialExtremesTests {

    private static final double DELTA = 1e-9;
    /** NumericExtremes samples every 0.01, so values over a range are close but not exact. */
    private static final double SAMPLED = 1e-2;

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

    private static ExponentialFunction power(final double base, final Function exponent) {
        return ExponentialFunction.builder().funcName("f").varName("x").base(base).exponent(exponent).build();
    }

    @Test
    void maxAndMinOfIncreasingExponential() {
        // 2^x ranges over (0, ∞)
        final ExponentialFunction f = power(2, polynomial(1, 0));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfIncreasingExponentialWithBoundedBelowExponent() {
        // e^(x²) ranges over [1, ∞)
        final ExponentialFunction f = power(Math.E, polynomial(1, 0, 0));

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(1.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfDecreasingExponential() {
        // (1/2)^(x²) ranges over (0, 1]: this gave a max of 0 and a min of 1
        final ExponentialFunction f = power(0.5, polynomial(1, 0, 0));

        assertEquals(1.0, f.getMaxValue(), DELTA);
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfBaseOne() {
        final ExponentialFunction f = power(1, polynomial(1, 0));

        assertEquals(1.0, f.getMaxValue(), DELTA);
        assertEquals(1.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinWithNonPositiveBaseThrow() {
        assertThrows(UnsupportedOperationException.class, () -> power(0, polynomial(1, 0)).getMaxValue());
        assertThrows(UnsupportedOperationException.class, () -> power(-2, polynomial(1, 0)).getMinValue());
    }

    @Test
    void maxAndMinOverRangeOfDecreasingExponential() {
        // (1/2)^x on [-1, 2]: max 2 at x = -1, min 1/4 at x = 2
        final ExponentialFunction f = power(0.5, polynomial(1, 0));
        final Range range = Range.closed(-1, 2);

        assertEquals(2.0, f.getMaxValue(range), SAMPLED);
        assertEquals(0.25, f.getMinValue(range), SAMPLED);
    }

    @Test
    void maxAndMinOverUnboundedRangeThrow() {
        // 2^x on [0, ∞): this sampled forever
        final ExponentialFunction f = power(2, polynomial(1, 0));

        assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.atLeast(0)));
        assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.atLeast(0)));
    }

    @Test
    void rangeKeepsIncludedFiniteBounds() {
        // 2^(1 - x²) ranges over (0, 2], and (1/2)^x over (0, ∞)
        assertEquals(List.of(Range.openClosed(0, 2)), power(2, polynomial(-1, 0, 1)).getRange());
        assertEquals(List.of(Range.greaterThan(0)), power(0.5, polynomial(1, 0)).getRange());
    }

    @Test
    void rangeLowerBoundThatUnderflowsToZeroIsExcluded() {
        // 2^(x² - 2000) is at least 2^-2000, which is 0 as a double, so the range is (0, ∞)
        assertEquals(List.of(Range.greaterThan(0)), power(2, polynomial(1, 0, -2000)).getRange());
    }

    @Test
    void rangeUpperBoundThatOverflowsIsExcluded() {
        // 2^(2000 - x²) is at most 2^2000, which is ∞ as a double, so the range is (0, ∞)
        assertEquals(List.of(Range.greaterThan(0)), power(2, polynomial(-1, 0, 2000)).getRange());
    }

    @Test
    void decreasingRangeBoundsThatOverflowOrUnderflowAreExcluded() {
        // (1/2)^(2000 - x²) is at least 2^-2000 = 0 as a double: (0, ∞)
        assertEquals(List.of(Range.greaterThan(0)), power(0.5, polynomial(-1, 0, 2000)).getRange());
        // (1/2)^(x² - 2000) is at most 2^2000 = ∞ as a double: (0, ∞)
        assertEquals(List.of(Range.greaterThan(0)), power(0.5, polynomial(1, 0, -2000)).getRange());
    }

    @Test
    void rangeEntirelyBeyondTheLargestDoubleCollapsesToInfinity() {
        // 2^(x² + 2000) and (1/2)^(-x² - 2000) are always at least 2^2000, more than a double
        // holds, so both ends are ∞ and neither is included
        final Range increasing = power(2, polynomial(1, 0, 2000)).getRange().get(0);
        final Range decreasing = power(0.5, polynomial(-1, 0, -2000)).getRange().get(0);

        for (final Range range : List.of(increasing, decreasing)) {
            assertEquals(Double.POSITIVE_INFINITY, range.getLowerBound());
            assertEquals(Double.POSITIVE_INFINITY, range.getUpperBound());
            assertFalse(range.isIncludeLowerBound());
            assertFalse(range.isIncludeUpperBound());
        }
    }

    @Test
    void defaultFunctionIsEToTheDefaultPolynomial() {
        final ExponentialFunction f = assertInstanceOf(ExponentialFunction.class, ExponentialFunction.defaultFunc());

        assertEquals("DefaultExponentialFunction", f.getFuncName());
        assertEquals(Math.E, f.getBase(), DELTA);
        assertEquals(PolynomialFunction.defaultFunc(), f.getExponent());
    }

    @Test
    void equalsComparesBaseAndExponent() {
        final ExponentialFunction f = power(2, polynomial(1, 0));

        assertTrue(f.equals(power(2, polynomial(1, 0))));
        assertFalse(f.equals(power(3, polynomial(1, 0))));
        assertFalse(f.equals(power(2, polynomial(1, 0, 0))));
        assertFalse(f.equals(polynomial(1, 0)));
    }
}
