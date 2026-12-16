package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link PolynomialFunction#getRange()}, getMaxValue(), getMinValue() and their
 * versions over a range.
 */
public class PolynomialRangeTests {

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

    private static void assertRange(final Range expected, final PolynomialFunction p) {
        final List<Range> range = p.getRange();
        assertEquals(1, range.size(), "range of " + p + ": " + range);
        assertEquals(expected.getLowerBound(), range.get(0).getLowerBound(), DELTA, "range of " + p);
        assertEquals(expected.getUpperBound(), range.get(0).getUpperBound(), DELTA, "range of " + p);
        assertEquals(expected.isIncludeLowerBound(), range.get(0).isIncludeLowerBound(), "range of " + p);
        assertEquals(expected.isIncludeUpperBound(), range.get(0).isIncludeUpperBound(), "range of " + p);
    }

    @Nested
    class WholeRange {

        @Test
        void constantIsASingleValue() {
            assertEquals(List.of(Range.singleton(5.0)), polynomial(5).getRange());
            assertEquals(List.of(Range.singleton(-2.5)), polynomial(-2.5).getRange());
        }

        @Test
        void zeroPolynomialIsZero() {
            assertEquals(List.of(Range.singleton(0.0)), polynomial().getRange());
        }

        @Test
        void oddDegreeTakesEveryValue() {
            // x, -3x + 1, x³ - x, -x⁵ + 4x²
            assertEquals(List.of(Range.all()), polynomial(1, 0).getRange());
            assertEquals(List.of(Range.all()), polynomial(-3, 1).getRange());
            assertEquals(List.of(Range.all()), polynomial(1, 0, -1, 0).getRange());
            assertEquals(List.of(Range.all()), polynomial(-1, 0, 0, 4, 0, 0).getRange());
        }

        @Test
        void upwardParabola() {
            // x² on [0, ∞); x² - 4x + 7 = (x - 2)² + 3 on [3, ∞)
            assertRange(Range.atLeast(0), polynomial(1, 0, 0));
            assertRange(Range.atLeast(3), polynomial(1, -4, 7));
        }

        @Test
        void downwardParabola() {
            // -x² + 2x = -(x - 1)² + 1 on (-∞, 1]
            assertRange(Range.atMost(1), polynomial(-1, 2, 0));
        }

        @Test
        void quarticWithTwoMinima() {
            // x⁴ - 2x² = (x² - 1)² - 1: lowest value -1 at x = ±1
            assertRange(Range.atLeast(-1), polynomial(1, 0, -2, 0, 0));
        }

        @Test
        void quarticWithUnequalMinima() {
            // x⁴ - 2x² + x: the lower of its two minima, near x = -1.10716 (checked with numpy.roots)
            final PolynomialFunction p = polynomial(1, 0, -2, 1, 0);
            final double lowest = p.getRange().get(0).getLowerBound();
            assertEquals(-2.0561728852, lowest, 1e-9);
            assertEquals(lowest, p.evaluate(-1.1071598716887687), 1e-12);
        }

        @Test
        void negativeQuartic() {
            // -x⁴ + 3 on (-∞, 3]
            assertRange(Range.atMost(3), polynomial(-1, 0, 0, 0, 3));
        }

        @Test
        void repeatedExponentsAreAdded() {
            // x² + x² - 8 = 2x² - 8 on [-8, ∞)
            final LinkedList<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(1, "x", 2));
            terms.add(new PolynomialTerm(1, "x", 2));
            terms.add(new PolynomialTerm(-8, "x", 0));
            assertRange(Range.atLeast(-8), new PolynomialFunction(terms, "p", "x"));
        }
    }

    @Nested
    class MaxAndMin {

        @Test
        void constant() {
            assertEquals(4.0, polynomial(4).getMaxValue());
            assertEquals(4.0, polynomial(4).getMinValue());
            assertEquals(0.0, polynomial().getMaxValue());
        }

        @Test
        void oddDegreeIsUnbounded() {
            // x³ - x, and -2x
            assertEquals(Double.POSITIVE_INFINITY, polynomial(1, 0, -1, 0).getMaxValue());
            assertEquals(Double.NEGATIVE_INFINITY, polynomial(1, 0, -1, 0).getMinValue());
            assertEquals(Double.POSITIVE_INFINITY, polynomial(-2, 0).getMaxValue());
            assertEquals(Double.NEGATIVE_INFINITY, polynomial(-2, 0).getMinValue());
        }

        @Test
        void evenDegreeHasOneFiniteSide() {
            // x² - 4x + 7 = (x - 2)² + 3, and -x² + 2x = -(x - 1)² + 1
            assertEquals(3.0, polynomial(1, -4, 7).getMinValue(), DELTA);
            assertEquals(Double.POSITIVE_INFINITY, polynomial(1, -4, 7).getMaxValue());
            assertEquals(1.0, polynomial(-1, 2, 0).getMaxValue(), DELTA);
            assertEquals(Double.NEGATIVE_INFINITY, polynomial(-1, 2, 0).getMinValue());
        }
    }

    @Nested
    class MaxAndMinOverARange {

        @Test
        void negativeValuesAreFound() {
            // -x² - 1 on [1, 2]: from -2 down to -5. The old code started from Double.MIN_VALUE, a tiny positive number.
            final PolynomialFunction p = polynomial(-1, 0, -1);
            assertEquals(-2.0, p.getMaxValue(Range.closed(1, 2)), DELTA);
            assertEquals(-5.0, p.getMinValue(Range.closed(1, 2)), DELTA);
        }

        @Test
        void interiorTurningPoint() {
            // x² - 4x + 7 = (x - 2)² + 3 on [0, 5]: lowest 3 at x = 2, highest 12 at x = 5
            final PolynomialFunction p = polynomial(1, -4, 7);
            assertEquals(3.0, p.getMinValue(Range.closed(0, 5)), DELTA);
            assertEquals(12.0, p.getMaxValue(Range.closed(0, 5)), DELTA);
        }

        @Test
        void turningPointOutsideTheRangeIsIgnored() {
            // (x - 2)² + 3 on [3, 4]: 4 to 7
            final PolynomialFunction p = polynomial(1, -4, 7);
            assertEquals(4.0, p.getMinValue(Range.closed(3, 4)), DELTA);
            assertEquals(7.0, p.getMaxValue(Range.closed(3, 4)), DELTA);
        }

        @Test
        void cubicWithBothTurningPointsInside() {
            // x³ - 3x on [-3, 3]: turning points ±1 give ±2, the ends give ±18
            final PolynomialFunction p = polynomial(1, 0, -3, 0);
            assertEquals(18.0, p.getMaxValue(Range.closed(-3, 3)), DELTA);
            assertEquals(-18.0, p.getMinValue(Range.closed(-3, 3)), DELTA);
            // on [-1.5, 1.5] the turning points win: 2 and -2
            assertEquals(2.0, p.getMaxValue(Range.closed(-1.5, 1.5)), DELTA);
            assertEquals(-2.0, p.getMinValue(Range.closed(-1.5, 1.5)), DELTA);
        }

        @Test
        void openBoundGivesTheValueApproached() {
            // x² on (1, 2): approaches 1 and 4
            final PolynomialFunction p = polynomial(1, 0, 0);
            assertEquals(1.0, p.getMinValue(Range.open(1, 2)), DELTA);
            assertEquals(4.0, p.getMaxValue(Range.open(1, 2)), DELTA);
        }

        @Test
        void infiniteBounds() {
            // x² on [1, ∞): min 1, max +∞; x³ on (-∞, 2]: min -∞, max 8
            assertEquals(1.0, polynomial(1, 0, 0).getMinValue(Range.atLeast(1)), DELTA);
            assertEquals(Double.POSITIVE_INFINITY, polynomial(1, 0, 0).getMaxValue(Range.atLeast(1)));
            assertEquals(Double.NEGATIVE_INFINITY, polynomial(1, 0, 0, 0).getMinValue(Range.atMost(2)));
            assertEquals(8.0, polynomial(1, 0, 0, 0).getMaxValue(Range.atMost(2)), DELTA);
            // -x⁴ on (-∞, 0]: max 0 at x = 0, min -∞
            assertEquals(0.0, polynomial(-1, 0, 0, 0, 0).getMaxValue(Range.atMost(0)), DELTA);
            assertEquals(Double.NEGATIVE_INFINITY, polynomial(-1, 0, 0, 0, 0).getMinValue(Range.atMost(0)));
        }

        @Test
        void singlePoint() {
            final PolynomialFunction p = polynomial(1, -4, 7);
            assertEquals(4.0, p.getMaxValue(Range.singleton(1.0)), DELTA);
            assertEquals(4.0, p.getMinValue(Range.singleton(1.0)), DELTA);
        }

        @Test
        void constantOverARange() {
            assertEquals(-3.0, polynomial(-3).getMaxValue(Range.closed(0, 10)));
            assertEquals(-3.0, polynomial(-3).getMinValue(Range.closed(0, 10)));
        }
    }

    @Nested
    class ExtremesOfNewPolynomials {

        @Test
        void addTermGivesANewPolynomialWithItsOwnExtremes() {
            // (x - 2)² + 3, plus 2, gives (x - 2)² + 5; the original keeps 3
            final PolynomialFunction p = polynomial(1, -4, 7);
            final PolynomialFunction shifted = p.addTerm(new PolynomialTerm(2, "x", 0));
            assertEquals(5.0, shifted.getMinValue(), DELTA);
            assertRange(Range.atLeast(5), shifted);
            assertEquals(3.0, p.getMinValue(), DELTA);
            assertRange(Range.atLeast(3), p);
        }

        @Test
        void addAndSubtractGiveNewPolynomials() {
            // x² - 1, + (-2x²) gives -x² - 1, and - (-2x²) gives 3x² - 1
            final PolynomialFunction p = polynomial(1, 0, -1);
            final PolynomialFunction sum = p.add(polynomial(-2, 0, 0));
            final PolynomialFunction difference = p.subtract(polynomial(-2, 0, 0));
            assertEquals(-1.0, sum.getMaxValue(), DELTA);
            assertEquals(Double.NEGATIVE_INFINITY, sum.getMinValue());
            assertEquals(-1.0, difference.getMinValue(), DELTA);
            assertEquals(Double.POSITIVE_INFINITY, difference.getMaxValue());
            assertEquals(-1.0, p.getMinValue(), DELTA);
            assertEquals(Double.POSITIVE_INFINITY, p.getMaxValue());
        }

        @Test
        void multiplyByTermGivesANewPolynomial() {
            // x² + 1, times -1, gives -x² - 1
            final PolynomialFunction p = polynomial(1, 0, 1);
            final PolynomialFunction negated = p.multiplyByTerm(new PolynomialTerm(-1, "x", 0));
            assertEquals(-1.0, negated.getMaxValue(), DELTA);
            assertEquals(Double.NEGATIVE_INFINITY, negated.getMinValue());
            assertEquals(1.0, p.getMinValue(), DELTA);
        }

        @Test
        void editingACopiedTermDoesNotChangeThePolynomial() {
            // getTerms hands out copies: changing one leaves x² - 4x + 7 and its minimum 3 alone
            final PolynomialFunction p = polynomial(1, -4, 7);
            p.getTerms().get(0).setCoefficient(-100);
            assertEquals(3.0, p.getMinValue(), DELTA);
            assertEquals(7.0, p.evaluate(0.0), DELTA);
        }

        @Test
        void termListCannotBeChanged() {
            final PolynomialFunction p = polynomial(1, -4, 7);
            assertThrows(UnsupportedOperationException.class,
                    () -> p.getTerms().add(new PolynomialTerm(1, "x", 5)));
        }

        @Test
        void termsPassedInAreNotKept() {
            // changing the list or a term after building leaves the polynomial alone
            final LinkedList<PolynomialTerm> terms = new LinkedList<>();
            final PolynomialTerm square = new PolynomialTerm(1, "x", 2);
            terms.add(square);
            final PolynomialFunction p = new PolynomialFunction(terms, "p", "x");
            terms.add(new PolynomialTerm(-50, "x", 0));
            square.setCoefficient(-1);
            assertEquals(0.0, p.getMinValue(), DELTA);
            assertEquals(4.0, p.evaluate(2.0), DELTA);
        }

        @Test
        void nonFiniteCoefficientGivesNaNExtremes() {
            final PolynomialFunction p = polynomial(Double.POSITIVE_INFINITY, 0, 1);
            assertEquals(true, Double.isNaN(p.getMaxValue()) && Double.isNaN(p.getMinValue()));
        }
    }
}
