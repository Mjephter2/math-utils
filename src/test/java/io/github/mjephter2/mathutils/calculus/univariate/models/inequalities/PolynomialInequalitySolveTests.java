package io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.EQUAL_TO;
import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.GREATER_THAN;
import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.GREATER_THAN_OR_EQUAL_TO;
import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.LESS_THAN;
import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.LESS_THAN_OR_EQUAL_TO;
import static io.github.mjephter2.mathutils.calculus.univariate.models.inequalities.InequalityType.NOT_EQUAL_TO;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link PolynomialInequality#solve()} with degree 2 and higher, solved from the real
 * roots of left - right. Each case gives p (type) 0 unless it says otherwise.
 */
public class PolynomialInequalitySolveTests {

    private static final double DELTA = 1e-9;
    private static final double INF = Double.POSITIVE_INFINITY;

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

    private static List<Range> solve(final InequalityType type, final PolynomialFunction left, final PolynomialFunction right) {
        final PolynomialInequality inequality = new PolynomialInequality(type, left, right);
        inequality.solve();
        return inequality.getSolution().getIntervals();
    }

    private static List<Range> solve(final InequalityType type, final PolynomialFunction p) {
        return solve(type, p, polynomial(0));
    }

    private static void assertRanges(final List<Range> expected, final List<Range> actual) {
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower bound included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper bound included in " + actual);
        }
    }

    @Nested
    class TwoRoots {
        // x² - 4 = (x - 2)(x + 2): positive outside [-2, 2], negative inside
        private final PolynomialFunction p = polynomial(1, 0, -4);

        @Test
        void greaterThan() {
            assertRanges(List.of(Range.lessThan(-2), Range.greaterThan(2)), solve(GREATER_THAN, p));
        }

        @Test
        void greaterThanOrEqualTo() {
            assertRanges(List.of(Range.atMost(-2), Range.atLeast(2)), solve(GREATER_THAN_OR_EQUAL_TO, p));
        }

        @Test
        void lessThan() {
            assertRanges(List.of(Range.open(-2, 2)), solve(LESS_THAN, p));
        }

        @Test
        void lessThanOrEqualTo() {
            assertRanges(List.of(Range.closed(-2, 2)), solve(LESS_THAN_OR_EQUAL_TO, p));
        }

        @Test
        void notEqualTo() {
            assertRanges(List.of(Range.lessThan(-2), Range.open(-2, 2), Range.greaterThan(2)), solve(NOT_EQUAL_TO, p));
        }

        @Test
        void equalToGivesTheRoots() {
            assertRanges(List.of(Range.closed(-2, -2), Range.closed(2, 2)), solve(EQUAL_TO, p));
        }
    }

    @Nested
    class NoRealRoots {
        // x² + 1 > 0 everywhere
        private final PolynomialFunction p = polynomial(1, 0, 1);

        @Test
        void alwaysPositive() {
            assertRanges(List.of(Range.all()), solve(GREATER_THAN, p));
            assertRanges(List.of(Range.all()), solve(GREATER_THAN_OR_EQUAL_TO, p));
            assertRanges(List.of(Range.all()), solve(NOT_EQUAL_TO, p));
        }

        @Test
        void neverNegativeOrZero() {
            assertRanges(List.of(), solve(LESS_THAN, p));
            assertRanges(List.of(), solve(LESS_THAN_OR_EQUAL_TO, p));
            assertRanges(List.of(), solve(EQUAL_TO, p));
        }

        @Test
        void alwaysNegative() {
            // -x² - 1 < 0 everywhere
            assertRanges(List.of(Range.all()), solve(LESS_THAN, polynomial(-1, 0, -1)));
            assertRanges(List.of(), solve(GREATER_THAN_OR_EQUAL_TO, polynomial(-1, 0, -1)));
        }
    }

    @Nested
    class DoubleRoot {
        // x² = 0 only at x = 0, positive elsewhere
        private final PolynomialFunction p = polynomial(1, 0, 0);

        @Test
        void greaterThanOrEqualToIsEverywhere() {
            assertRanges(List.of(Range.all()), solve(GREATER_THAN_OR_EQUAL_TO, p));
        }

        @Test
        void greaterThanSkipsTheRoot() {
            assertRanges(List.of(Range.lessThan(0), Range.greaterThan(0)), solve(GREATER_THAN, p));
        }

        @Test
        void lessThanOrEqualToIsOnlyTheRoot() {
            assertRanges(List.of(Range.closed(0, 0)), solve(LESS_THAN_OR_EQUAL_TO, p));
        }

        @Test
        void lessThanIsNowhere() {
            assertRanges(List.of(), solve(LESS_THAN, p));
        }

        @Test
        void shiftedDoubleRoot() {
            // (x - 3)² = x² - 6x + 9 ≤ 0 only at 3
            assertRanges(List.of(Range.closed(3, 3)), solve(LESS_THAN_OR_EQUAL_TO, polynomial(1, -6, 9)));
        }
    }

    @Nested
    class HigherDegrees {

        @Test
        void cubicWithThreeRoots() {
            // x³ - x = x(x - 1)(x + 1) > 0 on (-1, 0) ∪ (1, ∞)
            assertRanges(List.of(Range.open(-1, 0), Range.greaterThan(1)), solve(GREATER_THAN, polynomial(1, 0, -1, 0)));
            // ≤ 0 on (-∞, -1] ∪ [0, 1]
            assertRanges(List.of(Range.atMost(-1), Range.closed(0, 1)), solve(LESS_THAN_OR_EQUAL_TO, polynomial(1, 0, -1, 0)));
        }

        @Test
        void cubicWithOneRealRoot() {
            // x³ + x = x(x² + 1) ≥ 0 on [0, ∞)
            assertRanges(List.of(Range.atLeast(0)), solve(GREATER_THAN_OR_EQUAL_TO, polynomial(1, 0, 1, 0)));
        }

        @Test
        void quarticWithFourRoots() {
            // (x² - 1)(x² - 4) = x⁴ - 5x² + 4 < 0 on (-2, -1) ∪ (1, 2)
            assertRanges(List.of(Range.open(-2, -1), Range.open(1, 2)), solve(LESS_THAN, polynomial(1, 0, -5, 0, 4)));
        }

        @Test
        void tripleRootChangesSign() {
            // x³ ≥ 0 on [0, ∞)
            assertRanges(List.of(Range.atLeast(0)), solve(GREATER_THAN_OR_EQUAL_TO, polynomial(1, 0, 0, 0)));
        }

        @Test
        void negativeLeadingCoefficient() {
            // -x² + 4 ≥ 0 on [-2, 2]
            assertRanges(List.of(Range.closed(-2, 2)), solve(GREATER_THAN_OR_EQUAL_TO, polynomial(-1, 0, 4)));
        }

        @Test
        void irrationalRoots() {
            // x² - 2 < 0 on (-√2, √2)
            assertRanges(List.of(Range.open(-Math.sqrt(2), Math.sqrt(2))), solve(LESS_THAN, polynomial(1, 0, -2)));
        }
    }

    @Nested
    class BothSides {

        @Test
        void polynomialOnBothSides() {
            // x² > x, i.e. x² - x > 0: x < 0 or x > 1
            assertRanges(List.of(Range.lessThan(0), Range.greaterThan(1)), solve(GREATER_THAN, polynomial(1, 0, 0), polynomial(1, 0)));
        }

        @Test
        void constantOnTheRight() {
            // x² ≤ 9: [-3, 3]
            assertRanges(List.of(Range.closed(-3, 3)), solve(LESS_THAN_OR_EQUAL_TO, polynomial(1, 0, 0), polynomial(9)));
        }

        @Test
        void squaresCancelToLinear() {
            // x² + x ≥ x² + 2, i.e. x - 2 ≥ 0: x ≥ 2 (solved as linear)
            assertRanges(List.of(Range.atLeast(2)), solve(GREATER_THAN_OR_EQUAL_TO, polynomial(1, 1, 0), polynomial(1, 0, 2)));
        }
    }

    @Nested
    class DomainsThatUseIt {

        @Test
        void squareRootOfAQuadratic() {
            // √(x² - 4) needs x² - 4 ≥ 0
            assertRanges(List.of(Range.atMost(-2), Range.atLeast(2)),
                    new SquareRootFunction("r", "x", polynomial(1, 0, -4)).getDomain().getIntervals());
        }

        @Test
        void squareRootOfADownwardQuadratic() {
            // √(4 - x²) needs 4 - x² ≥ 0
            assertRanges(List.of(Range.closed(-2, 2)),
                    new SquareRootFunction("r", "x", polynomial(-1, 0, 4)).getDomain().getIntervals());
        }

        @Test
        void logOfAPositiveQuadratic() {
            // ln(x² + 1) needs x² + 1 > 0, which holds everywhere
            assertRanges(List.of(Range.all()), new NaturalLogFunction("l", "x", polynomial(1, 0, 1)).getDomain().getIntervals());
        }

        @Test
        void logOfXSquared() {
            // ln(x²) needs x² > 0: every x except 0
            assertRanges(List.of(Range.lessThan(0), Range.greaterThan(0)),
                    new NaturalLogFunction("l", "x", polynomial(1, 0, 0)).getDomain().getIntervals());
        }
    }
}
