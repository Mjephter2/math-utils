package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link RadicalFunction#getRange()}: the body's range mapped through the root.
 */
public class RadicalRangeTests {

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

    private static void assertRange(final Range expected, final Function f) {
        final List<Range> range = f.getRange().getIntervals();
        assertEquals(1, range.size(), "range: " + range);
        assertEquals(expected.getLowerBound(), range.get(0).getLowerBound(), DELTA, "lower bound");
        assertEquals(expected.getUpperBound(), range.get(0).getUpperBound(), DELTA, "upper bound");
        assertEquals(expected.isIncludeLowerBound(), range.get(0).isIncludeLowerBound(), "lower bound included");
        assertEquals(expected.isIncludeUpperBound(), range.get(0).isIncludeUpperBound(), "upper bound included");
    }

    @Nested
    class EvenRoot {

        @Test
        void linearBodyStartsAtZero() {
            // √x and √(3 - 2x): the body takes every value, the root every value from 0
            assertRange(Range.atLeast(0), new SquareRootFunction("r", "x", polynomial(1, 0)));
            assertRange(Range.atLeast(0), new SquareRootFunction("r", "x", polynomial(-2, 3)));
        }

        @Test
        void bodyAboveZeroStartsAtItsRoot() {
            // √(x² + 4): the body is at least 4, so [2, ∞). The old code said [0, ∞).
            assertRange(Range.atLeast(2), new SquareRootFunction("r", "x", polynomial(1, 0, 4)));
            // ⁴√(x² + 16): [2, ∞)
            assertRange(Range.atLeast(2), root(4, polynomial(1, 0, 16)));
        }

        @Test
        void bodyWithAMaximumEndsAtItsRoot() {
            // √(9 - x²): the body is at most 9, so [0, 3]
            assertRange(Range.closed(0, 3), new SquareRootFunction("r", "x", polynomial(-1, 0, 9)));
        }

        @Test
        void bodyThatIsNeverPositiveExceptZero() {
            // √(-x²): only x = 0 is allowed, giving {0}
            assertRange(Range.singleton(0.0), new SquareRootFunction("r", "x", polynomial(-1, 0, 0)));
        }

        @Test
        void bodyThatIsAlwaysNegativeGivesNothing() {
            // √(-x² - 1): no x is allowed
            assertEquals(RealSet.empty(), new SquareRootFunction("r", "x", polynomial(-1, 0, -1)).getRange());
        }

        @Test
        void constantBody() {
            // √9 = 3, and √-4 has no value
            assertRange(Range.singleton(3.0), new SquareRootFunction("r", "x", polynomial(9)));
            assertEquals(RealSet.empty(), new SquareRootFunction("r", "x", polynomial(-4)).getRange());
        }

        @Test
        void exponentialBodyNeverReachesZero() {
            // √(e^x): e^x takes (0, ∞), so (0, ∞)
            final ExponentialFunction ex = ExponentialFunction.builder().funcName("e").varName("x")
                    .base(Math.E).exponent(polynomial(1, 0)).build();
            assertEquals(RealSet.of(Range.greaterThan(0)), new SquareRootFunction("r", "x", ex).getRange());
        }

        @Test
        void logBodyStartsAtZero() {
            // √(ln x): ln x takes every value, so [0, ∞)
            assertRange(Range.atLeast(0),
                    new SquareRootFunction("r", "x", new NaturalLogFunction("l", "x", polynomial(1, 0))));
        }
    }

    @Nested
    class OddRoot {

        @Test
        void linearBodyTakesEveryValue() {
            assertEquals(RealSet.of(Range.all()), root(3, polynomial(1, 0)).getRange());
            assertEquals(RealSet.of(Range.all()), root(5, polynomial(-2, 7)).getRange());
        }

        @Test
        void bodyWithAMinimumStartsAtItsRoot() {
            // ∛(x² - 8): the body is at least -8, so [-2, ∞)
            assertRange(Range.atLeast(-2), root(3, polynomial(1, 0, -8)));
        }

        @Test
        void bodyWithAMaximumEndsAtItsRoot() {
            // ∛(27 - x²): the body is at most 27, so (-∞, 3]
            assertRange(Range.atMost(3), root(3, polynomial(-1, 0, 27)));
        }

        @Test
        void negativeConstantBody() {
            // ∛-8 = -2
            assertRange(Range.singleton(-2.0), root(3, polynomial(-8)));
        }

        @Test
        void exponentialBodyNeverReachesZero() {
            // ∛(e^x): (0, ∞)
            final ExponentialFunction ex = ExponentialFunction.builder().funcName("e").varName("x")
                    .base(Math.E).exponent(polynomial(1, 0)).build();
            assertEquals(RealSet.of(Range.greaterThan(0)), root(3, ex).getRange());
        }
    }

    @Test
    void everyValueInTheRangeIsReached() {
        // √(x² + 4) is 2 at x = 0 and √(9 - x²) is 3 at x = 0 and 0 at x = 3
        assertEquals(2.0, new SquareRootFunction("r", "x", polynomial(1, 0, 4)).evaluate(0.0), DELTA);
        final SquareRootFunction f = new SquareRootFunction("r", "x", polynomial(-1, 0, 9));
        assertEquals(3.0, f.evaluate(0.0), DELTA);
        assertEquals(0.0, f.evaluate(3.0), DELTA);
    }
}
