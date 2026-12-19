package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.TestRanges;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LinearInequality#solve()}, including sides that are the zero polynomial
 * (no terms), such as x ≥ 0.
 */
public class LinearInequalitySolveTests {

    /** ax + b, with no term for a zero coefficient, so polynomial(0, 0) has no terms at all. */
    private static PolynomialFunction polynomial(final double a, final double b) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        if (a != 0) {
            terms.add(new PolynomialTerm(a, "x", 1));
        }
        if (b != 0) {
            terms.add(new PolynomialTerm(b, "x", 0));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static List<Range> solve(final InequalityType type, final PolynomialFunction left, final PolynomialFunction right) {
        final LinearInequality inequality = new LinearInequality(type, left, right);
        inequality.solve();
        return inequality.getSolution().getIntervals();
    }

    private static final PolynomialFunction ZERO = polynomial(0, 0);

    // ---------- a side with no terms ----------

    @Nested
    class ZeroSide {

        @Test
        void xAtLeastZero() {
            assertEquals(List.of(Range.atLeast(0)), solve(InequalityType.GREATER_THAN_OR_EQUAL_TO, polynomial(1, 0), ZERO));
        }

        @Test
        void xGreaterThanZero() {
            assertEquals(List.of(Range.greaterThan(0)), solve(InequalityType.GREATER_THAN, polynomial(1, 0), ZERO));
        }

        @Test
        void xLessThanZero() {
            assertEquals(List.of(Range.lessThan(0)), solve(InequalityType.LESS_THAN, polynomial(1, 0), ZERO));
        }

        @Test
        void zeroOnTheLeft() {
            // 0 ≤ 2x - 4 means x ≥ 2
            assertEquals(List.of(Range.atLeast(2)), solve(InequalityType.LESS_THAN_OR_EQUAL_TO, ZERO, polynomial(2, -4)));
        }

        @Test
        void negativeSlopeOverZero() {
            // -x > 0 means x < 0
            assertEquals(List.of(Range.lessThan(0)), solve(InequalityType.GREATER_THAN, polynomial(-1, 0), ZERO));
        }

        @Test
        void boundIsPositiveZero() {
            // -3x ≥ 0 gives x ≤ 0, not x ≤ -0
            final Range solution = solve(InequalityType.GREATER_THAN_OR_EQUAL_TO, polynomial(-3, 0), ZERO).get(0);
            assertEquals(0.0, solution.getUpperBound());
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(solution.getUpperBound()));
        }
    }

    // ---------- general linear inequalities ----------

    @Nested
    class General {

        @ParameterizedTest(name = "{0}x + {1} (type {4}) {2}x + {3}")
        @CsvSource({
                "2, -4, 0, 0, GREATER_THAN_OR_EQUAL_TO, 2, true",
                "1, 1, 3, -1, LESS_THAN, 1, false",
                "-2, 6, 0, 0, LESS_THAN_OR_EQUAL_TO, 3, true",
                "3, 0, 1, 5, GREATER_THAN, 2.5, false",
        })
        void boundIsWhereBothSidesMeet(final double a, final double b, final double c, final double d,
                                       final InequalityType type, final double bound, final boolean inclusive) {
            final List<Range> solution = solve(type, polynomial(a, b), polynomial(c, d));
            assertEquals(1, solution.size());
            final Range range = solution.get(0);
            final boolean lowerUnbounded = range.getLowerBound() == Double.NEGATIVE_INFINITY;
            assertEquals(bound, lowerUnbounded ? range.getUpperBound() : range.getLowerBound(), 1e-12);
            assertEquals(inclusive, lowerUnbounded ? range.isIncludeUpperBound() : range.isIncludeLowerBound());
        }

        @Test
        void xOnBothSides() {
            // x + 1 < 3x - 1 means x > 1
            assertEquals(List.of(Range.greaterThan(1)), solve(InequalityType.LESS_THAN, polynomial(1, 1), polynomial(3, -1)));
        }

        @Test
        void notEqualExcludesOnePoint() {
            // 2x ≠ 4 means x ≠ 2, also with a negative slope
            assertEquals(TestRanges.allExcept(2.0), solve(InequalityType.NOT_EQUAL_TO, polynomial(2, 0), polynomial(0, 4)));
            assertEquals(TestRanges.allExcept(2.0), solve(InequalityType.NOT_EQUAL_TO, polynomial(-2, 0), polynomial(0, -4)));
        }

        @Test
        void equalToIsSolvedAsAnEquation() {
            // x = 0, 2x - 4 = 0, and -2x = 6 (a negative slope does not flip an equation)
            assertEquals(List.of(Range.singleton(0.0)), solve(InequalityType.EQUAL_TO, polynomial(1, 0), ZERO));
            assertEquals(List.of(Range.singleton(2.0)), solve(InequalityType.EQUAL_TO, polynomial(2, -4), ZERO));
            assertEquals(List.of(Range.singleton(-3.0)), solve(InequalityType.EQUAL_TO, polynomial(-2, 0), polynomial(0, 6)));
            // x on both sides: 3x + 1 = x + 5 means x = 2
            assertEquals(List.of(Range.singleton(2.0)), solve(InequalityType.EQUAL_TO, polynomial(3, 1), polynomial(1, 5)));
        }

        @Test
        void equalToWithZeroSlope() {
            // 0 = 0 holds for every x, 1 = 0 for none, and x + 1 = x + 1 for every x
            assertEquals(List.of(Range.all()), solve(InequalityType.EQUAL_TO, ZERO, polynomial(0, 0)));
            assertEquals(List.of(), solve(InequalityType.EQUAL_TO, polynomial(0, 1), ZERO));
            assertEquals(List.of(Range.all()), solve(InequalityType.EQUAL_TO, polynomial(1, 1), polynomial(1, 1)));
            assertEquals(List.of(), solve(InequalityType.EQUAL_TO, polynomial(1, 1), polynomial(1, 2)));
        }

        @Test
        void equalToLogsAWarning() {
            final Logger logger = Logger.getLogger(LinearInequality.class.getName());
            final List<LogRecord> records = new ArrayList<>();
            final Handler handler = new Handler() {
                @Override
                public void publish(final LogRecord record) {
                    records.add(record);
                }

                @Override
                public void flush() {
                }

                @Override
                public void close() {
                }
            };
            logger.addHandler(handler);
            try {
                solve(InequalityType.EQUAL_TO, polynomial(2, -4), ZERO);
                assertEquals(1, records.size());
                assertEquals(Level.WARNING, records.get(0).getLevel());
                assertTrue(records.get(0).getMessage().contains("presented as equality"));

                // A real inequality logs nothing
                records.clear();
                solve(InequalityType.LESS_THAN, polynomial(2, -4), ZERO);
                assertTrue(records.isEmpty());
            } finally {
                logger.removeHandler(handler);
            }
        }

        @Test
        void sidesAreUnchanged() {
            final PolynomialFunction left = polynomial(2, -4);
            final PolynomialFunction right = polynomial(1, 1);
            solve(InequalityType.LESS_THAN, left, right);
            assertEquals(polynomial(2, -4), left);
            assertEquals(polynomial(1, 1), right);
        }
    }

    // ---------- no x left after reducing ----------

    @Nested
    class NoSlope {

        @ParameterizedTest(name = "0 {0} {1} holds: {2}")
        @CsvSource({
                "LESS_THAN, 1, true", "LESS_THAN, 0, false", "LESS_THAN, -1, false",
                "LESS_THAN_OR_EQUAL_TO, 0, true", "LESS_THAN_OR_EQUAL_TO, -1, false",
                "GREATER_THAN, -1, true", "GREATER_THAN, 0, false",
                "GREATER_THAN_OR_EQUAL_TO, 0, true", "GREATER_THAN_OR_EQUAL_TO, 1, false",
                "NOT_EQUAL_TO, 1, true", "NOT_EQUAL_TO, 0, false",
        })
        void holdsEverywhereOrNowhere(final InequalityType type, final double constant, final boolean holds) {
            // x + 0 (type) x + constant reduces to 0 (type) constant
            final List<Range> solution = solve(type, polynomial(1, 0), polynomial(1, constant));
            assertEquals(holds ? List.of(Range.all()) : List.of(), solution);
        }

        @Test
        void bothSidesZero() {
            assertEquals(List.of(Range.all()), solve(InequalityType.GREATER_THAN_OR_EQUAL_TO, ZERO, polynomial(0, 0)));
            assertEquals(List.of(), solve(InequalityType.GREATER_THAN, ZERO, polynomial(0, 0)));
        }
    }

    // ---------- callers that used to fail on x ≥ 0 ----------

    @Nested
    class Callers {

        @Test
        void naturalLogOfXIsDefinedForPositiveX() {
            assertEquals(RealSet.of(Range.greaterThan(0)), new NaturalLogFunction("l", "x", polynomial(1, 0)).getDomain());
        }

        @Test
        void naturalLogOfALinearBody() {
            // ln(3 - x) for x < 3
            assertEquals(RealSet.of(Range.lessThan(3)), new NaturalLogFunction("l", "x", polynomial(-1, 3)).getDomain());
        }

        @Test
        void polynomialInequalityWithZeroRightSide() {
            final PolynomialInequality inequality = new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO,
                    polynomial(1, 0), ZERO);
            inequality.solve();
            assertEquals(RealSet.of(Range.atLeast(0)), inequality.getSolution());
        }

        @Test
        void squareRootOfXStillWorks() {
            assertEquals(RealSet.of(Range.atLeast(0)), new SquareRootFunction("r", "x", polynomial(1, 0)).getDomain());
        }
    }
}
