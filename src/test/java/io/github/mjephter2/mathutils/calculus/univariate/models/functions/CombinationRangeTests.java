package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for getRange() on {@link CompositeFunction} (a product) and {@link ComplexFunction}
 * (a sum), and for {@link Range#multiply} and {@link Range#add}, which they use.
 */
public class CombinationRangeTests {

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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static SquareRootFunction sqrt(final Function body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("l", "x", body);
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return ComplexFunction.builder().funcName("s").varName("x").functions(List.of(terms)).build();
    }

    private static void assertRanges(final List<Range> expected, final RealSet values) {
        final List<Range> actual = values.getIntervals();
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower bound included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper bound included in " + actual);
        }
    }

    @Nested
    class RangeHelpers {

        @Test
        void multiplyByAPositiveNumberKeepsTheOrder() {
            assertEquals(Range.closedOpen(2, 6), Range.multiply(Range.closedOpen(1, 3), 2));
            assertEquals(Range.atLeast(3), Range.multiply(Range.atLeast(1), 3));
        }

        @Test
        void multiplyByANegativeNumberSwapsTheBounds() {
            // [1, 3) · -2 = (-6, -2]
            assertEquals(Range.openClosed(-6, -2), Range.multiply(Range.closedOpen(1, 3), -2));
            // [0, ∞) · -1 = (-∞, 0]
            assertEquals(Range.atMost(0), Range.multiply(Range.atLeast(0), -1));
        }

        @Test
        void multiplyByZeroGivesZero() {
            assertEquals(Range.singleton(0.0), Range.multiply(Range.all(), 0));
            assertEquals(Range.singleton(0.0), Range.multiply(Range.open(1, 2), 0));
        }

        @Test
        void addShiftsBothBounds() {
            assertEquals(Range.open(3, 5), Range.add(Range.open(1, 3), 2));
            assertEquals(Range.atMost(-1), Range.add(Range.atMost(1), -2));
            assertEquals(Range.all(), Range.add(Range.all(), 7));
        }
    }

    @Nested
    class Products {

        @Test
        void productOfPolynomials() {
            // x · x = x², at least 0
            assertRanges(List.of(Range.atLeast(0)), product(polynomial(1, 0), polynomial(1, 0)).getRange());
        }

        @Test
        void productOfPolynomialsWithAMinimum() {
            // (x - 1)(x + 3) = x² + 2x - 3, at least -4 (at x = -1)
            assertRanges(List.of(Range.atLeast(-4)), product(polynomial(1, -1), polynomial(1, 3)).getRange());
        }

        @Test
        void oddDegreeProductTakesEveryValue() {
            // x · x² = x³
            assertRanges(List.of(Range.all()), product(polynomial(1, 0), polynomial(1, 0, 0)).getRange());
        }

        @Test
        void constantsAreMultipliedIn() {
            // -2 · x² = -2x², at most 0
            assertRanges(List.of(Range.atMost(0)), product(constant(-2), polynomial(1, 0, 0)).getRange());
            // 3 · 2 = 6
            assertRanges(List.of(Range.singleton(6.0)), product(constant(3), constant(2)).getRange());
        }

        @Test
        void constantTimesASquareRoot() {
            // 3√x: √x takes [0, ∞)
            assertRanges(List.of(Range.atLeast(0)), product(constant(3), sqrt(polynomial(1, 0))).getRange());
            // -3√(x² + 4): √(x² + 4) takes [2, ∞)
            assertRanges(List.of(Range.atMost(-6)), product(constant(-3), sqrt(polynomial(1, 0, 4))).getRange());
        }

        @Test
        void constantTimesSine() {
            // -2 sin x takes [-2, 2]
            assertRanges(List.of(Range.closed(-2, 2)), product(constant(-2), sine()).getRange());
        }

        @Test
        void constantPolynomialTimesALog() {
            // 0.5 · ln(x² + 1), the 0.5 given as a polynomial: ln(x² + 1) takes [0, ∞)
            assertRanges(List.of(Range.atLeast(0)), product(polynomial(0.5), ln(polynomial(1, 0, 1))).getRange());
        }

        @Test
        void zeroTimesAFunctionIsZero() {
            // 0 · sin x
            assertRanges(List.of(Range.singleton(0.0)), product(constant(0), sine()).getRange());
        }

        @Test
        void singleNonPolynomialFactor() {
            // sin x alone
            assertRanges(List.of(Range.closed(-1, 1)), product(sine()).getRange());
        }

        @Test
        void otherProductsThrow() {
            // x · sin x
            assertThrows(UnsupportedOperationException.class, () -> product(polynomial(1, 0), sine()).getRange());
            // sin x · √x
            assertThrows(UnsupportedOperationException.class, () -> product(sine(), sqrt(polynomial(1, 0))).getRange());
        }

        @Test
        void asPolynomialMultipliesPolynomialsAndConstants() {
            // 2 · (x + 1) · (x - 1) = 2x² - 2
            final Optional<PolynomialFunction> polynomial =
                    product(constant(2), polynomial(1, 1), polynomial(1, -1)).asPolynomial();
            assertTrue(polynomial.isPresent());
            assertEquals(polynomial(2, 0, -2), polynomial.get());
        }

        @Test
        void asPolynomialIsEmptyWithOtherFactors() {
            assertEquals(Optional.empty(), product(polynomial(1, 0), sine()).asPolynomial());
        }
    }

    @Nested
    class Sums {

        @Test
        void sumOfPolynomials() {
            // x² + (-2x) + 1 = (x - 1)², at least 0
            assertRanges(List.of(Range.atLeast(0)),
                    sum(product(polynomial(1, 0, 0)), product(polynomial(-2, 0)), product(constant(1))).getRange());
        }

        @Test
        void sumOfProductsOfPolynomials() {
            // x · x + 3 · (-1) = x² - 3, at least -3
            assertRanges(List.of(Range.atLeast(-3)),
                    sum(product(polynomial(1, 0), polynomial(1, 0)), product(constant(3), constant(-1))).getRange());
        }

        @Test
        void termsThatCancelLeaveAConstant() {
            // x + (-x) + 5 = 5
            assertRanges(List.of(Range.singleton(5.0)),
                    sum(product(polynomial(1, 0)), product(polynomial(-1, 0)), product(constant(5))).getRange());
        }

        @Test
        void constantPlusSine() {
            // 1 + sin x takes [0, 2]
            assertRanges(List.of(Range.closed(0, 2)), sum(product(constant(1)), product(sine())).getRange());
        }

        @Test
        void constantPlusScaledSquareRoot() {
            // -4 + 2√x takes [-4, ∞)
            assertRanges(List.of(Range.atLeast(-4)),
                    sum(product(constant(-4)), product(constant(2), sqrt(polynomial(1, 0)))).getRange());
        }

        @Test
        void singleTerm() {
            // -sin x alone
            assertRanges(List.of(Range.closed(-1, 1)), sum(product(constant(-1), sine())).getRange());
        }

        @Test
        void emptySumIsZero() {
            assertRanges(List.of(Range.singleton(0.0)), sum().getRange());
        }

        @Test
        void otherSumsThrow() {
            // x + sin x
            assertThrows(UnsupportedOperationException.class,
                    () -> sum(product(polynomial(1, 0)), product(sine())).getRange());
            // sin x + √x
            assertThrows(UnsupportedOperationException.class,
                    () -> sum(product(sine()), product(sqrt(polynomial(1, 0)))).getRange());
            // 1 + x · sin x: the one other term has no range
            assertThrows(UnsupportedOperationException.class,
                    () -> sum(product(constant(1)), product(polynomial(1, 0), sine())).getRange());
        }
    }
}
