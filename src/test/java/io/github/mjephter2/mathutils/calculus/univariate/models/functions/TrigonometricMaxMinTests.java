package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link TrigonometricFunction#getMaxValue()}, {@link TrigonometricFunction#getMaxValue(Range)},
 * {@link TrigonometricFunction#getMinValue()} and {@link TrigonometricFunction#getMinValue(Range)}:
 * exact extremes (the supremum and infimum) from the function's values, never sampled.
 */
public class TrigonometricMaxMinTests {

    private static final double DELTA = 1e-12;
    private static final double PI = Math.PI;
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

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder().funcName("t").varName("x")
                .trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static void assertMaxMin(final double expectedMax, final double expectedMin,
                                     final TrigonometricFunction f, final Range range) {
        assertEquals(expectedMax, f.getMaxValue(range), DELTA, "max over " + range);
        assertEquals(expectedMin, f.getMinValue(range), DELTA, "min over " + range);
    }

    @Nested
    class WholeDomain {

        @ParameterizedTest
        @EnumSource(value = TrigonometricFunctionType.class, names = {"SINE", "COSINE"})
        void sineAndCosineAreBetweenMinusOneAndOne(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, x());
            assertEquals(1, f.getMaxValue(), DELTA);
            assertEquals(-1, f.getMinValue(), DELTA);
        }

        @ParameterizedTest
        @EnumSource(value = TrigonometricFunctionType.class, names = {"TANGENT", "COTANGENT", "SECANT", "COSECANT"})
        void unboundedTypes(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, x());
            assertEquals(INF, f.getMaxValue());
            assertEquals(-INF, f.getMinValue());
        }

        @Test
        void scaledAndShiftedInner() {
            // sin(3x - 2) still reaches ±1
            final TrigonometricFunction f = trig(SINE, polynomial(3, -2));
            assertEquals(1, f.getMaxValue(), DELTA);
            assertEquals(-1, f.getMinValue(), DELTA);
        }

        @Test
        void constantInner() {
            // cos(π/3) = 1/2 everywhere
            final TrigonometricFunction f = trig(COSINE, polynomial(PI / 3));
            assertEquals(0.5, f.getMaxValue(), DELTA);
            assertEquals(0.5, f.getMinValue(), DELTA);
        }

        @Test
        void nonPolynomialInner() {
            // sin(√x): √x covers [0, ∞), more than a period, so [-1, 1]
            final TrigonometricFunction f = trig(SINE, new SquareRootFunction("s", "x", x()));
            assertEquals(1, f.getMaxValue(), DELTA);
            assertEquals(-1, f.getMinValue(), DELTA);
        }

        @Test
        void noValueThrows() {
            // tan(π/2) is an asymptote, so tan of that constant takes no real value
            final TrigonometricFunction f = trig(TANGENT, polynomial(PI / 2));
            assertThrows(ArithmeticException.class, f::getMaxValue);
            assertThrows(ArithmeticException.class, f::getMinValue);
        }
    }

    @Nested
    class OverARange {

        @Test
        void sineOverAQuarterTurn() {
            // sin x on [0, π/4]: increasing, from 0 to √2/2
            assertMaxMin(Math.sqrt(2) / 2, 0, trig(SINE, x()), Range.closed(0, PI / 4));
        }

        @Test
        void sineWithATurningPointInside() {
            // sin x on [π/4, π]: max 1 at π/2, min 0 at π
            assertMaxMin(1, 0, trig(SINE, x()), Range.closed(PI / 4, PI));
        }

        @Test
        void cosineWithATurningPointInside() {
            // cos x on [-π/3, 2π/3]: max 1 at 0, min -1/2 at 2π/3
            assertMaxMin(1, -0.5, trig(COSINE, x()), Range.closed(-PI / 3, 2 * PI / 3));
        }

        @Test
        void openRangeGivesTheSupremum() {
            // sin x on (0, π/2): never reaches 0 or 1, but they are its bounds
            assertMaxMin(1, 0, trig(SINE, x()), Range.open(0, PI / 2));
        }

        @Test
        void longerThanAPeriod() {
            assertMaxMin(1, -1, trig(COSINE, x()), Range.closed(0, 7));
            assertMaxMin(1, -1, trig(SINE, x()), Range.atLeast(0));
        }

        @Test
        void scaledInner() {
            // sin(2x) on [0, π/2]: angles [0, π], max 1 at x = π/4, min 0
            assertMaxMin(1, 0, trig(SINE, polynomial(2, 0)), Range.closed(0, PI / 2));
        }

        @Test
        void quadraticInner() {
            // cos(x²) on [-1, 1]: angles [0, 1], max cos 0 = 1, min cos 1
            assertMaxMin(1, Math.cos(1), trig(COSINE, polynomial(1, 0, 0)), Range.closed(-1, 1));
        }

        @Test
        void negativeSlopeInner() {
            // sin(-x) on [0, π/2]: angles [-π/2, 0], max 0, min -1
            assertMaxMin(0, -1, trig(SINE, polynomial(-1, 0)), Range.closed(0, PI / 2));
        }

        @Test
        void tangentAwayFromAsymptotes() {
            // tan x on [-π/4, π/4]: from -1 to 1
            assertMaxMin(1, -1, trig(TANGENT, x()), Range.closed(-PI / 4, PI / 4));
        }

        @Test
        void tangentUpToAnAsymptote() {
            // tan x on [0, π/2): from 0 up to +∞
            assertMaxMin(INF, 0, trig(TANGENT, x()), Range.closedOpen(0, PI / 2));
        }

        @Test
        void tangentAcrossAnAsymptote() {
            // tan x on [1, 2]: runs to +∞ before π/2 and comes back from -∞ after it
            assertMaxMin(INF, -INF, trig(TANGENT, x()), Range.closed(1, 2));
        }

        @Test
        void cotangentDecreasing() {
            // cot x on [π/4, π/2]: from 1 down to 0
            assertMaxMin(1, 0, trig(COTANGENT, x()), Range.closed(PI / 4, PI / 2));
        }

        @Test
        void secantNearZero() {
            // sec x on [-π/3, π/4]: min 1 at 0, max sec(-π/3) = 2
            assertMaxMin(2, 1, trig(SECANT, x()), Range.closed(-PI / 3, PI / 4));
        }

        @Test
        void cosecantOnBothSidesOfAnAsymptote() {
            // csc x on [-π/2, π/2] without the asymptote at 0: (-∞, -1] ∪ [1, ∞)
            assertMaxMin(INF, -INF, trig(COSECANT, x()), Range.closed(-PI / 2, PI / 2));
        }

        @Test
        void cosecantOnOneSide() {
            // csc x on [π/6, π/2]: from 2 down to 1
            assertMaxMin(2, 1, trig(COSECANT, x()), Range.closed(PI / 6, PI / 2));
        }

        @Test
        void singlePoint() {
            // sin x on {π/6} = 1/2
            assertMaxMin(0.5, 0.5, trig(SINE, x()), Range.singleton(PI / 6));
        }

        @Test
        void constantInnerOverAnyRange() {
            assertMaxMin(0.5, 0.5, trig(SINE, polynomial(PI / 6)), Range.closed(-10, 10));
        }

        @Test
        void singleAsymptotePointThrows() {
            // tan x at π/2 has no real value
            final TrigonometricFunction f = trig(TANGENT, x());
            assertThrows(ArithmeticException.class, () -> f.getMaxValue(Range.singleton(PI / 2)));
            assertThrows(ArithmeticException.class, () -> f.getMinValue(Range.singleton(PI / 2)));
        }

        @Test
        void nonPolynomialInnerThrows() {
            final TrigonometricFunction f = trig(SINE, new SquareRootFunction("s", "x", x()));
            assertThrows(UnsupportedOperationException.class, () -> f.getMaxValue(Range.closed(0, 1)));
            assertThrows(UnsupportedOperationException.class, () -> f.getMinValue(Range.closed(0, 1)));
        }
    }
}
