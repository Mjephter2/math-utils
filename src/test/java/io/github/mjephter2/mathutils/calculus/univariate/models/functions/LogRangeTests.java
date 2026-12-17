package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link LogFunction#getRange()}: the body's positive values mapped through the log.
 */
public class LogRangeTests {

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

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("f", "x", body);
    }

    private static LogFunction log(final double base, final Function body) {
        return LogFunction.builder().funcName("f").varName("x").base(base).body(body).build();
    }

    private static void assertRanges(final List<Range> expected, final Function f) {
        final List<Range> actual = f.getRange();
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower bound included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper bound included in " + actual);
        }
    }

    @Nested
    class NaturalLog {

        @Test
        void lnX() {
            // x takes every positive value, so ln x takes every real
            assertRanges(List.of(Range.all()), ln(polynomial(1, 0)));
        }

        @Test
        void bodyBoundedBelowByOne() {
            // x² + 1 ≥ 1, so ln(x² + 1) ≥ 0
            assertRanges(List.of(Range.atLeast(0)), ln(polynomial(1, 0, 1)));
        }

        @Test
        void bodyBoundedBelowByE() {
            // x² + e ≥ e, so ln(x² + e) ≥ 1
            assertRanges(List.of(Range.atLeast(1)), ln(polynomial(1, 0, Math.E)));
        }

        @Test
        void bodyTouchingZero() {
            // x² ≥ 0, but ln only sees x² > 0: every real
            assertRanges(List.of(Range.all()), ln(polynomial(1, 0, 0)));
        }

        @Test
        void bodyBoundedAbove() {
            // 1 - x² ≤ 1, so ln(1 - x²) ≤ 0 where it is defined
            assertRanges(List.of(Range.atMost(0)), ln(polynomial(-1, 0, 1)));
        }

        @Test
        void bodyBetweenZeroAndOne() {
            // 1/(x² + 1) takes (0, 1], so its ln takes (-∞, 0]
            final Function body = RationalFunction.builder().funcName("r").varName("x")
                    .numerator(ConstantFunction.builder().funcName("c").value(1).build())
                    .denominator(polynomial(1, 0, 1)).build();
            assertRanges(List.of(Range.atMost(0)), ln(body));
        }

        @Test
        void bodyWithOpenUpperBound() {
            // x²/(x² + 1) takes [0, 1); ln sees (0, 1), so it takes (-∞, 0)
            final Function body = RationalFunction.builder().funcName("r").varName("x")
                    .numerator(polynomial(1, 0, 0)).denominator(polynomial(1, 0, 1)).build();
            assertRanges(List.of(Range.lessThan(0)), ln(body));
        }

        @Test
        void bodyNeverPositive() {
            // -x² - 1 < 0: ln is never defined, so there are no values
            assertRanges(List.of(), ln(polynomial(-1, 0, -1)));
        }

        @Test
        void constantBody() {
            assertRanges(List.of(Range.singleton(1.0)), ln(polynomial(Math.E)));
        }

        @Test
        void squareRootBody() {
            // √(x² + 1) ≥ 1, so ln √(x² + 1) ≥ 0
            assertRanges(List.of(Range.atLeast(0)), ln(new SquareRootFunction("r", "x", polynomial(1, 0, 1))));
        }
    }

    @Nested
    class OtherBases {

        @Test
        void baseTen() {
            // x² + 100 ≥ 100, so log₁₀(x² + 100) ≥ 2
            assertRanges(List.of(Range.atLeast(2)), log(10, polynomial(1, 0, 100)));
        }

        @Test
        void baseTwoOfABoundedBody() {
            // 8 - x² ≤ 8, so log₂(8 - x²) ≤ 3
            assertRanges(List.of(Range.atMost(3)), log(2, polynomial(-1, 0, 8)));
        }

        @Test
        void baseBelowOneReversesTheOrder() {
            // x² + 1 ≥ 1, and log base 1/2 is decreasing, so log_{1/2}(x² + 1) ≤ 0
            assertRanges(List.of(Range.atMost(0)), log(0.5, polynomial(1, 0, 1)));
        }

        @Test
        void baseBelowOneOfABodyBetweenZeroAndOne() {
            // 1 - x² takes (0, 1] where positive, so log_{1/2}(1 - x²) takes [0, ∞)
            assertRanges(List.of(Range.atLeast(0)), log(0.5, polynomial(-1, 0, 1)));
        }

        @Test
        void baseBelowOneOfX() {
            assertRanges(List.of(Range.all()), log(0.5, polynomial(1, 0)));
        }

        @Test
        void invalidBasesThrow() {
            assertThrows(UnsupportedOperationException.class, () -> log(1, polynomial(1, 0)).getRange());
            assertThrows(UnsupportedOperationException.class, () -> log(0, polynomial(1, 0)).getRange());
            assertThrows(UnsupportedOperationException.class, () -> log(-2, polynomial(1, 0)).getRange());
        }
    }
}
