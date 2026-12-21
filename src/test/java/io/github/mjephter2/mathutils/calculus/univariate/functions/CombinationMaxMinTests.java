package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.TestRanges;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for getMaxValue() and getMinValue() over the whole domain of products
 * ({@link CompositeFunction}), sums ({@link ComplexFunction}) and fractions
 * ({@link RationalFunction}), which are the bounds of getRange(); for
 * {@link Range#supremum(List)} and {@link Range#infimum(List)}, which they use; and for
 * {@link RationalFunction#getMaxValue(Range)} and {@link RationalFunction#getMinValue(Range)}.
 */
public class CombinationMaxMinTests {

    private static final double DELTA = 1e-9;
    private static final double SAMPLING = 1e-4;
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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static SquareRootFunction sqrt(final UnivariateFunction body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static NaturalLogFunction ln(final UnivariateFunction body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return ComplexFunction.builder().funcName("s").varName("x").functions(List.of(terms)).build();
    }

    private static RationalFunction quotient(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("q").varName("x")
                .numerator(numerator).denominator(denominator).build();
    }

    @Nested
    class SupremumAndInfimum {

        @Test
        void singleClosedRange() {
            assertEquals(5.0, RealSet.of(List.of(Range.closed(2, 5))).supremum());
            assertEquals(2.0, RealSet.of(List.of(Range.closed(2, 5))).infimum());
        }

        @Test
        void excludedBoundsStillCount() {
            // (2, 5): the bounds are not reached but are still the supremum and infimum
            assertEquals(5.0, RealSet.of(List.of(Range.open(2, 5))).supremum());
            assertEquals(2.0, RealSet.of(List.of(Range.open(2, 5))).infimum());
        }

        @Test
        void unionInAnyOrder() {
            // [2, 5] ∪ [-1, 0): order does not matter
            final List<Range> ranges = List.of(Range.closed(2, 5), Range.closedOpen(-1, 0));
            assertEquals(5.0, RealSet.of(ranges).supremum());
            assertEquals(-1.0, RealSet.of(ranges).infimum());
        }

        @Test
        void unboundedRanges() {
            // (-∞, 0) ∪ (0, ∞)
            assertEquals(INF, RealSet.of(TestRanges.allExcept(0.0)).supremum());
            assertEquals(-INF, RealSet.of(TestRanges.allExcept(0.0)).infimum());
        }

        @Test
        void singlePoint() {
            assertEquals(3.0, RealSet.of(List.of(Range.closed(3, 3))).supremum());
            assertEquals(3.0, RealSet.of(List.of(Range.closed(3, 3))).infimum());
        }

        @Test
        void noRangesThrow() {
            assertThrows(ArithmeticException.class, () -> RealSet.empty().supremum());
            assertThrows(ArithmeticException.class, () -> RealSet.empty().infimum());
        }
    }

    @Nested
    class Products {

        @Test
        void xTimesX() {
            // x · x = x²: [0, ∞)
            final CompositeFunction f = product(polynomial(1, 0), polynomial(1, 0));
            assertEquals(INF, f.getMaxValue());
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void differenceOfSquares() {
            // (x - 1)(x + 1) = x² - 1: [-1, ∞)
            final CompositeFunction f = product(polynomial(1, -1), polynomial(1, 1));
            assertEquals(INF, f.getMaxValue());
            assertEquals(-1.0, f.getMinValue(), DELTA);
        }

        @Test
        void negativeConstantTimesSine() {
            // -2 · sin x: [-2, 2]
            final CompositeFunction f = product(constant(-2), sine());
            assertEquals(2.0, f.getMaxValue(), DELTA);
            assertEquals(-2.0, f.getMinValue(), DELTA);
        }

        @Test
        void constantTimesSquareRoot() {
            // 3 · √x: [0, ∞)
            final CompositeFunction f = product(constant(3), sqrt(polynomial(1, 0)));
            assertEquals(INF, f.getMaxValue());
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void negativeConstantTimesCubic() {
            // -1 · x³ takes every value
            final CompositeFunction f = product(constant(-1), polynomial(1, 0, 0, 0));
            assertEquals(INF, f.getMaxValue());
            assertEquals(-INF, f.getMinValue());
        }

        @Test
        void productWithoutAnExactRangeThrows() {
            // x · sin x has no exact range
            final CompositeFunction f = product(polynomial(1, 0), sine());
            assertThrows(UnsupportedOperationException.class, f::getMaxValue);
            assertThrows(UnsupportedOperationException.class, f::getMinValue);
        }

        @Test
        void fractionOverALogarithmIsUnbounded() {
            // 1 / ln x takes every value but 0
            final RationalFunction f = quotient(polynomial(1), ln(polynomial(1, 0)));
            assertEquals(Double.POSITIVE_INFINITY, f.getMaxValue());
            assertEquals(Double.NEGATIVE_INFINITY, f.getMinValue());
        }
    }

    @Nested
    class Sums {

        @Test
        void onePlusSine() {
            // 1 + sin x: [0, 2]
            final ComplexFunction f = sum(product(constant(1)), product(sine()));
            assertEquals(2.0, f.getMaxValue(), DELTA);
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void xSquaredPlusOne() {
            // x² + 1: [1, ∞)
            final ComplexFunction f = sum(product(polynomial(1, 0, 0)), product(constant(1)));
            assertEquals(INF, f.getMaxValue());
            assertEquals(1.0, f.getMinValue(), DELTA);
        }

        @Test
        void downwardParabola() {
            // -x² + 4x: (-∞, 4], top at x = 2
            final ComplexFunction f = sum(product(polynomial(-1, 0, 0)), product(polynomial(4, 0)));
            assertEquals(4.0, f.getMaxValue(), DELTA);
            assertEquals(-INF, f.getMinValue());
        }

        @Test
        void constantPlusSquareRoot() {
            // -3 + √x: [-3, ∞)
            final ComplexFunction f = sum(product(constant(-3)), product(sqrt(polynomial(1, 0))));
            assertEquals(INF, f.getMaxValue());
            assertEquals(-3.0, f.getMinValue(), DELTA);
        }

        @Test
        void sumWithoutAnExactRangeThrows() {
            // x + sin x has no exact range
            final ComplexFunction f = sum(product(polynomial(1, 0)), product(sine()));
            assertThrows(UnsupportedOperationException.class, f::getMaxValue);
            assertThrows(UnsupportedOperationException.class, f::getMinValue);
        }
    }

    @Nested
    class Fractions {

        @Test
        void bounded() {
            // 2x/(x² + 1): [-1, 1], reached at x = ±1
            final RationalFunction f = quotient(polynomial(2, 0), polynomial(1, 0, 1));
            assertEquals(1.0, f.getMaxValue(), DELTA);
            assertEquals(-1.0, f.getMinValue(), DELTA);
        }

        @Test
        void supremumNotReached() {
            // x²/(x² + 1): [0, 1), 1 only approached at ±∞
            final RationalFunction f = quotient(polynomial(1, 0, 0), polynomial(1, 0, 1));
            assertEquals(1.0, f.getMaxValue(), DELTA);
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void infimumNotReached() {
            // 1/(x² + 1): (0, 1], 0 only approached at ±∞
            final RationalFunction f = quotient(constant(1), polynomial(1, 0, 1));
            assertEquals(1.0, f.getMaxValue(), DELTA);
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void pole() {
            // 1/x: (-∞, 0) ∪ (0, ∞)
            final RationalFunction f = quotient(constant(1), polynomial(1, 0));
            assertEquals(INF, f.getMaxValue());
            assertEquals(-INF, f.getMinValue());
        }

        @Test
        void evenPole() {
            // 1/x²: (0, ∞)
            final RationalFunction f = quotient(constant(1), polynomial(1, 0, 0));
            assertEquals(INF, f.getMaxValue());
            assertEquals(0.0, f.getMinValue(), DELTA);
        }

        @Test
        void hole() {
            // (x² - 1)/(x - 1) = x + 1 except at x = 1: every value but 2
            final RationalFunction f = quotient(polynomial(1, 0, -1), polynomial(1, -1));
            assertEquals(INF, f.getMaxValue());
            assertEquals(-INF, f.getMinValue());
        }

        @Test
        void constantOverConstant() {
            // 6/3 = 2
            final RationalFunction f = quotient(constant(6), constant(3));
            assertEquals(2.0, f.getMaxValue(), DELTA);
            assertEquals(2.0, f.getMinValue(), DELTA);
        }

        @Test
        void fractionWithoutAKnownRangeThrows() {
            // 1 / (ln x - x): its range cannot be worked out exactly
            final UnivariateFunction f = Functions.parseUnivariate("1/(ln(x) - x)");
            assertThrows(UnsupportedOperationException.class, f::getMaxValue);
            assertThrows(UnsupportedOperationException.class, f::getMinValue);
        }

        @Test
        void fractionOfALogarithmHasItsTurningPointAsMaximum() {
            // ln x / x turns at x = e, where it is 1/e, and goes to -∞ as x goes to 0
            final RationalFunction f = quotient(ln(polynomial(1, 0)), polynomial(1, 0));
            assertEquals(Math.exp(-1), f.getMaxValue(), 1e-12);
            assertEquals(Double.NEGATIVE_INFINITY, f.getMinValue());
        }
    }

    @Nested
    class FractionsOverARange {

        @Test
        void bellCurve() {
            // 1/(x² + 1) on [-1, 2]: highest 1 at x = 0, lowest 1/5 at x = 2
            final RationalFunction f = quotient(constant(1), polynomial(1, 0, 1));
            assertEquals(1.0, f.getMaxValue(Range.closed(-1, 2)), SAMPLING);
            assertEquals(0.2, f.getMinValue(Range.closed(-1, 2)), SAMPLING);
        }

        @Test
        void holeInsideTheRange() {
            // (x² - 1)/(x - 1) on [0, 3], undefined at 1: highest 4 at x = 3, lowest 1 at x = 0
            final RationalFunction f = quotient(polynomial(1, 0, -1), polynomial(1, -1));
            assertEquals(4.0, f.getMaxValue(Range.closed(0, 3)), SAMPLING);
            assertEquals(1.0, f.getMinValue(Range.closed(0, 3)), SAMPLING);
        }

        @Test
        void excludedEndpointsAreApproached() {
            // x/(x² + 1) on (0, 1): increasing, so values approach 0 and 1/2 without reaching them
            final RationalFunction f = quotient(polynomial(1, 0), polynomial(1, 0, 1));
            assertEquals(0.5, f.getMaxValue(Range.open(0, 1)), SAMPLING);
            assertEquals(0.0, f.getMinValue(Range.open(0, 1)), SAMPLING);
        }

        @Test
        void rangeOutsideTheDomainThrows() {
            // 1/(x - 1) on [1, 1]: x = 1 is not in the domain
            final RationalFunction f = quotient(constant(1), polynomial(1, -1));
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.closed(1, 1)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.closed(1, 1)));
        }

        @Test
        void unboundedRangeThrows() {
            final RationalFunction f = quotient(constant(1), polynomial(1, 0, 1));
            assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.all()));
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.atLeast(0)));
        }
    }
}
