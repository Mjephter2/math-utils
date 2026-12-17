package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Tests for the highest and lowest values of logarithms (over the whole domain from the range,
 * over a range numerically), the default log function and equality.
 */
public class LogFunctionExtremesTests {

    private static final double DELTA = 1e-9;
    /** NumericExtremes samples every 0.01, so values over a range are close but not exact. */
    private static final double SAMPLED = 1e-3;

    /** x² + 1, positive everywhere with its lowest value 1 at x = 0. */
    private static PolynomialFunction xSquaredPlusOne() {
        return new PolynomialFunction(new LinkedList<>(List.of(
                new PolynomialTerm(1, "x", 2),
                new PolynomialTerm(1, "x", 0))), "b", "x");
    }

    /** x */
    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "b", "x");
    }

    private static LogFunction log(final double base, final Function body) {
        return LogFunction.builder().funcName("f").varName("x").base(base).body(body).build();
    }

    @Test
    void maxAndMinOfIncreasingLog() {
        // ln(x² + 1) ranges over [0, ∞)
        final LogFunction f = log(Math.E, xSquaredPlusOne());

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(0.0, f.getMinValue(), DELTA);
    }

    @Test
    void maxAndMinOfDecreasingLog() {
        // log base 1/2 of (x² + 1) ranges over (-∞, 0]: this gave a max of -∞ and a min of 0
        final LogFunction f = log(0.5, xSquaredPlusOne());

        assertEquals(0.0, f.getMaxValue(), DELTA);
        assertEquals(Double.NEGATIVE_INFINITY, f.getMinValue());
    }

    @Test
    void maxAndMinOfLogOfX() {
        // log base 10 of x takes every real value
        final LogFunction f = log(10, x());

        assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
        assertEquals(Double.NEGATIVE_INFINITY, f.getMinValue());
    }

    @Test
    void maxAndMinWithInvalidBaseThrow() {
        assertThrows(UnsupportedOperationException.class, () -> log(1, x()).getMaxValue());
        assertThrows(UnsupportedOperationException.class, () -> log(-2, x()).getMinValue());
    }

    @Test
    void maxAndMinOverRange() {
        // log base 2 of (x² + 1) on [-1, 3]: max log2(10), min log2(1) = 0
        final LogFunction f = log(2, xSquaredPlusOne());
        final Range range = Range.closed(-1, 3);

        assertEquals(Math.log(10) / Math.log(2), f.getMaxValue(range), SAMPLED);
        assertEquals(0.0, f.getMinValue(range), SAMPLED);
    }

    @Test
    void maxAndMinOverRangeOfDecreasingLog() {
        // log base 1/2 of (x² + 1) on [-1, 1]: max 0 at x = 0, min log½(2) = -1 at x = ±1
        final LogFunction f = log(0.5, xSquaredPlusOne());
        final Range range = Range.closed(-1, 1);

        assertEquals(0.0, f.getMaxValue(range), SAMPLED);
        assertEquals(-1.0, f.getMinValue(range), SAMPLED);
    }

    @Test
    void maxAndMinOverRangeOnlyUseTheDomain() {
        // ln x on [-5, e]: only (0, e] counts, so the max is 1
        final LogFunction f = log(Math.E, x());

        assertEquals(1.0, f.getMaxValue(Range.closed(-5, Math.E)), SAMPLED);
    }

    @Test
    void maxOverUnboundedRangeThrows() {
        // ln x on [1, ∞): this sampled forever
        final LogFunction f = log(Math.E, x());

        assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.atLeast(1)));
        assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.atLeast(1)));
    }

    @Test
    void maxOverRangeOutsideTheDomainThrows() {
        // ln x on [-3, -1]: undefined everywhere
        final LogFunction f = log(Math.E, x());

        assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(-3, -1)));
        assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(-3, -1)));
    }

    @Test
    void defaultFunctionIsNaturalLogOfDefaultPolynomial() {
        final LogFunction f = assertInstanceOf(LogFunction.class, LogFunction.defaultFunction());

        assertEquals("DefaultLogFunction", f.getFuncName());
        assertEquals("x", f.getVarName());
        assertEquals(Math.E, f.getBase(), DELTA);
        assertEquals(PolynomialFunction.defaultFunc(), f.getBody());
    }

    @Test
    void equalsComparesBaseAndBody() {
        final LogFunction f = log(2, x());

        assertTrue(f.equals(log(2, x())));
        assertFalse(f.equals(log(3, x())));
        assertFalse(f.equals(log(2, xSquaredPlusOne())));
        assertFalse(f.equals(x()));
    }
}
