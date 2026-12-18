package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link ExponentialFunction#getRange()}.
 */
public class ExponentialRangeTests {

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

    private static ExponentialFunction power(final double base, final Function exponent) {
        return ExponentialFunction.builder().funcName("f").varName("x").base(base).exponent(exponent).build();
    }

    private static void assertRange(final Range expected, final Function f) {
        final List<Range> range = f.getRange().getIntervals();
        assertEquals(1, range.size(), "range: " + range);
        assertEquals(expected.getLowerBound(), range.get(0).getLowerBound(), DELTA, "lower bound");
        assertEquals(expected.getUpperBound(), range.get(0).getUpperBound(), DELTA, "upper bound");
        assertEquals(expected.isIncludeLowerBound(), range.get(0).isIncludeLowerBound(), "lower bound included");
        assertEquals(expected.isIncludeUpperBound(), range.get(0).isIncludeUpperBound(), "upper bound included");
    }

    @Nested
    class BaseAboveOne {

        @Test
        void linearExponentGivesAllPositiveNumbers() {
            // e^x and 2^(3x - 1) take every value in (0, ∞), never 0
            assertEquals(RealSet.of(Range.greaterThan(0)), power(Math.E, polynomial(1, 0)).getRange());
            assertEquals(RealSet.of(Range.greaterThan(0)), power(2, polynomial(3, -1)).getRange());
        }

        @Test
        void upwardParabolaExponentStartsAtItsMinimum() {
            // 2^(x² - 2x + 3) = 2^((x - 1)² + 2): from 2² = 4 up
            assertRange(Range.atLeast(4), power(2, polynomial(1, -2, 3)));
        }

        @Test
        void downwardParabolaExponentHasAMaximum() {
            // e^(-x²): (0, 1], the bell curve
            assertRange(Range.openClosed(0, 1), power(Math.E, polynomial(-1, 0, 0)));
        }

        @Test
        void squareRootExponentStartsAtOne() {
            // e^√x: √x takes [0, ∞), so [1, ∞)
            assertRange(Range.atLeast(1), power(Math.E, new SquareRootFunction("r", "x", polynomial(1, 0))));
        }

        @Test
        void logExponentGivesAllPositiveNumbers() {
            // 2^(ln x): ln x takes every value
            assertEquals(RealSet.of(Range.greaterThan(0)),
                    power(2, new NaturalLogFunction("l", "x", polynomial(1, 0))).getRange());
        }

        @Test
        void constantExponentIsOneValue() {
            // 3^2 = 9
            assertRange(Range.singleton(9.0), power(3, ConstantFunction.builder().funcName("c").value(2).build()));
        }
    }

    @Nested
    class BaseBelowOne {

        @Test
        void linearExponentGivesAllPositiveNumbers() {
            assertEquals(RealSet.of(Range.greaterThan(0)), power(0.5, polynomial(1, 0)).getRange());
        }

        @Test
        void upwardParabolaExponentHasAMaximum() {
            // (1/2)^(x² + 1): the exponent is at least 1, so (0, 1/2]
            assertRange(Range.openClosed(0, 0.5), power(0.5, polynomial(1, 0, 1)));
        }

        @Test
        void downwardParabolaExponentHasAMinimum() {
            // (1/2)^(-x² + 2): the exponent is at most 2, so [1/4, ∞)
            assertRange(Range.atLeast(0.25), power(0.5, polynomial(-1, 0, 2)));
        }

        @Test
        void squareRootExponentEndsAtOne() {
            // (1/3)^√x: (0, 1]
            assertRange(Range.openClosed(0, 1), power(1.0 / 3, new SquareRootFunction("r", "x", polynomial(1, 0))));
        }
    }

    @Nested
    class OtherBases {

        @Test
        void baseOneIsAlwaysOne() {
            assertEquals(RealSet.of(Range.singleton(1.0)), power(1, polynomial(1, 0)).getRange());
        }

        @Test
        void zeroBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(0, polynomial(1, 0)).getRange());
        }

        @Test
        void negativeBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(-2, polynomial(1, 0)).getRange());
        }

        @Test
        void notANumberBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(Double.NaN, polynomial(1, 0)).getRange());
        }
    }

    @Test
    void everyValueOfTheRangeIsReached() {
        // e^(-x²) reaches 1 at x = 0 and gets close to 0 far out, but never 0
        final ExponentialFunction f = power(Math.E, polynomial(-1, 0, 0));
        assertEquals(1.0, f.evaluate(0.0), DELTA);
        assertEquals(true, f.evaluate(10.0) > 0 && f.evaluate(10.0) < 1e-40);
    }
}
