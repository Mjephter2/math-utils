package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NumericLimitTests {

    /** Largest difference allowed between expected and actual values for smooth functions. */
    private static final double ALLOWED_ERROR = 1e-8;

    /** Largest difference allowed for functions that are not smooth at the point. */
    private static final double ALLOWED_ERROR_NOT_SMOOTH = 1e-5;

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    @Nested
    class ContinuousFunctions {

        @ParameterizedTest
        @ValueSource(doubles = {-3.5, -1, 0, 0.25, 2, 10})
        void polynomialLimitIsItsValue(final double point) {
            final DoubleUnaryOperator f = x -> 3 * x * x - 2 * x + 5;
            assertEquals(f.applyAsDouble(point), NumericLimit.limit(f, point), ALLOWED_ERROR);
        }

        @Test
        void constant() {
            assertEquals(7.0, NumericLimit.limit(x -> 7.0, 4), ALLOWED_ERROR);
        }

        @Test
        void linear() {
            assertEquals(3.0, NumericLimit.limit(x -> 2 * x + 1, 1), ALLOWED_ERROR);
        }

        @Test
        void sineAndCosine() {
            assertEquals(1.0, NumericLimit.limit(Math::sin, Math.PI / 2), ALLOWED_ERROR);
            assertEquals(-1.0, NumericLimit.limit(Math::cos, Math.PI), ALLOWED_ERROR);
        }

        @Test
        void exponentialAndLog() {
            assertEquals(Math.E, NumericLimit.limit(Math::exp, 1), ALLOWED_ERROR);
            assertEquals(Math.log(5), NumericLimit.limit(Math::log, 5), ALLOWED_ERROR);
        }

        @Test
        void largeValuesUseRelativeTolerance() {
            // e^20 ≈ 4.85e8
            assertEquals(Math.exp(20), NumericLimit.limit(Math::exp, 20), Math.exp(20) * 1e-9);
        }

        @Test
        void farFromOrigin() {
            assertEquals(1e6 + 1, NumericLimit.limit(x -> x + 1, 1e6), 1e-3);
        }

        @Test
        void absoluteValueKink() {
            assertEquals(0.0, NumericLimit.limit(Math::abs, 0), ALLOWED_ERROR);
        }
    }

    @Nested
    class RemovableDiscontinuities {

        @Test
        void sinXOverX() {
            assertEquals(1.0, NumericLimit.limit(x -> Math.sin(x) / x, 0), ALLOWED_ERROR);
        }

        @Test
        void oneMinusCosOverXSquared() {
            assertEquals(0.5, NumericLimit.limit(x -> (1 - Math.cos(x)) / (x * x), 0), 1e-6);
        }

        @Test
        void expMinusOneOverX() {
            assertEquals(1.0, NumericLimit.limit(x -> (Math.exp(x) - 1) / x, 0), ALLOWED_ERROR);
        }

        @Test
        void cancellingRationalFunction() {
            // (x² - 1)/(x - 1) → 2 at x = 1
            assertEquals(2.0, NumericLimit.limit(x -> (x * x - 1) / (x - 1), 1), ALLOWED_ERROR);
        }

        @Test
        void pointValueIsIgnored() {
            // Defined as 100 at x = 2 but 4 everywhere near it.
            final DoubleUnaryOperator f = x -> x == 2 ? 100 : x * x;
            assertEquals(4.0, NumericLimit.limit(f, 2), ALLOWED_ERROR);
        }

        @Test
        void functionIsNeverEvaluatedAtThePoint() {
            final AtomicBoolean touched = new AtomicBoolean();
            NumericLimit.limit(x -> {
                if (x == 0) {
                    touched.set(true);
                }
                return x == 0 ? Double.NaN : Math.sin(x) / x;
            }, 0);
            assertFalse(touched.get());
        }
    }

    @Nested
    class OneSidedLimits {

        @Test
        void squareRootFromTheRight() {
            assertEquals(0.0, NumericLimit.rightLimit(Math::sqrt, 0), ALLOWED_ERROR_NOT_SMOOTH);
        }

        @Test
        void squareRootFromTheLeftIsUndefined() {
            assertThrows(ArithmeticException.class, () -> NumericLimit.leftLimit(Math::sqrt, 0));
        }

        @Test
        void stepFunctionSides() {
            final DoubleUnaryOperator step = x -> x < 0 ? -1.0 : 1.0;
            assertEquals(-1.0, NumericLimit.leftLimit(step, 0), ALLOWED_ERROR);
            assertEquals(1.0, NumericLimit.rightLimit(step, 0), ALLOWED_ERROR);
        }

        @Test
        void signOfXOverAbsX() {
            final DoubleUnaryOperator f = x -> x / Math.abs(x);
            assertEquals(-1.0, NumericLimit.leftLimit(f, 0), ALLOWED_ERROR);
            assertEquals(1.0, NumericLimit.rightLimit(f, 0), ALLOWED_ERROR);
        }

        @Test
        void floorAtAnInteger() {
            assertEquals(2.0, NumericLimit.leftLimit(Math::floor, 3), ALLOWED_ERROR);
            assertEquals(3.0, NumericLimit.rightLimit(Math::floor, 3), ALLOWED_ERROR);
        }

        @Test
        void oneSidedEqualsTwoSidedForContinuousFunctions() {
            final DoubleUnaryOperator f = x -> x * Math.exp(x);
            assertEquals(NumericLimit.limit(f, 0.5), NumericLimit.leftLimit(f, 0.5), ALLOWED_ERROR);
            assertEquals(NumericLimit.limit(f, 0.5), NumericLimit.rightLimit(f, 0.5), ALLOWED_ERROR);
        }
    }

    @Nested
    class JumpDiscontinuities {

        @Test
        void stepFunctionHasNoTwoSidedLimit() {
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(x -> x < 0 ? 0.0 : 1.0, 0));
        }

        @Test
        void floorHasNoLimitAtIntegers() {
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(Math::floor, 2));
        }

        @Test
        void floorHasALimitBetweenIntegers() {
            assertEquals(2.0, NumericLimit.limit(Math::floor, 2.5), ALLOWED_ERROR);
        }

        @Test
        void errorMessageNamesBothSides() {
            final ArithmeticException e = assertThrows(ArithmeticException.class,
                    () -> NumericLimit.limit(x -> x < 0 ? -1.0 : 1.0, 0));
            assertTrue(e.getMessage().contains("left limit is -1"), e.getMessage());
            assertTrue(e.getMessage().contains("right limit is 1"), e.getMessage());
        }
    }

    @Nested
    class InfiniteLimits {

        @Test
        void oneOverXSquaredIsPositiveInfinity() {
            assertEquals(Double.POSITIVE_INFINITY, NumericLimit.limit(x -> 1 / (x * x), 0));
        }

        @Test
        void minusOneOverXSquaredIsNegativeInfinity() {
            assertEquals(Double.NEGATIVE_INFINITY, NumericLimit.limit(x -> -1 / (x * x), 0));
        }

        @Test
        void oneOverXSidesDiffer() {
            assertEquals(Double.NEGATIVE_INFINITY, NumericLimit.leftLimit(x -> 1 / x, 0));
            assertEquals(Double.POSITIVE_INFINITY, NumericLimit.rightLimit(x -> 1 / x, 0));
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(x -> 1 / x, 0));
        }

        @Test
        void naturalLogAtZeroFromTheRight() {
            // Grows slowly (by ln 2 per halving), but without bound.
            assertEquals(Double.NEGATIVE_INFINITY, NumericLimit.rightLimit(Math::log, 0));
        }

        @Test
        void tangentAtHalfPi() {
            assertEquals(Double.POSITIVE_INFINITY, NumericLimit.leftLimit(Math::tan, Math.PI / 2));
            assertEquals(Double.NEGATIVE_INFINITY, NumericLimit.rightLimit(Math::tan, Math.PI / 2));
        }

        @Test
        void shiftedPole() {
            // 1/(x - 3)² at 3
            assertEquals(Double.POSITIVE_INFINITY, NumericLimit.limit(x -> 1 / ((x - 3) * (x - 3)), 3));
        }
    }

    @Nested
    class LimitsThatDoNotExist {

        @Test
        void sinOfOneOverXOscillates() {
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(x -> Math.sin(1 / x), 0));
        }

        @Test
        void logOfNegativeIsUndefined() {
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(Math::log, -1));
        }

        @Test
        void undefinedMessageNamesTheSide() {
            final ArithmeticException e = assertThrows(ArithmeticException.class,
                    () -> NumericLimit.limit(Math::sqrt, 0));
            assertTrue(e.getMessage().contains("left"), e.getMessage());
        }
    }

    @Nested
    class Validation {

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        void nonFinitePointIsRejected(final double point) {
            assertThrows(IllegalArgumentException.class, () -> NumericLimit.limit(Math::exp, point));
            assertThrows(IllegalArgumentException.class, () -> NumericLimit.leftLimit(Math::exp, point));
            assertThrows(IllegalArgumentException.class, () -> NumericLimit.rightLimit(Math::exp, point));
        }

        @Test
        void nullFunctionIsRejected() {
            assertThrows(NullPointerException.class, () -> NumericLimit.limit((DoubleUnaryOperator) null, 0));
            assertThrows(NullPointerException.class, () -> NumericLimit.limit((UnivariateFunction) null, 0));
            assertThrows(NullPointerException.class, () -> NumericLimit.leftLimit(null, 0));
            assertThrows(NullPointerException.class, () -> NumericLimit.rightLimit(null, 0));
        }

        @Test
        void exceptionFromFunctionPropagates() {
            assertThrows(IllegalStateException.class, () -> NumericLimit.limit(x -> {
                throw new IllegalStateException("boom");
            }, 0));
        }
    }

    @Nested
    class LibraryFunctions {

        @Test
        void polynomialFunctionModel() {
            // 3x² - 2x + 5 at 2 → 13
            assertEquals(13.0, NumericLimit.limit(polynomial(3, -2, 5), 2), ALLOWED_ERROR);
        }

        @Test
        void tangentFunctionModelAtZero() {
            final TrigonometricFunction tan = TrigonometricFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.TANGENT)
                    .innerFunction(polynomial(1, 0))
                    .build();
            assertEquals(0.0, NumericLimit.limit(tan, 0), ALLOWED_ERROR);
        }

        @Test
        void cosineFunctionModel() {
            final TrigonometricFunction cos = TrigonometricFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.COSINE)
                    .innerFunction(polynomial(2, 0))
                    .build();
            // cos(2x) at π/2 → -1
            assertEquals(-1.0, NumericLimit.limit(cos, Math.PI / 2), ALLOWED_ERROR);
        }
    }

    @Nested
    class RemainingCases {

        @Test
        void finiteLeftAndInfiniteRightSideThrow() {
            // 0 from the left, 1/x grows without bound from the right
            final DoubleUnaryOperator f = x -> x < 0 ? 0 : 1 / x;
            assertThrows(ArithmeticException.class, () -> NumericLimit.limit(f, 0));
        }

        @Test
        void positiveValuesFallingWithoutSettlingThrow() {
            // 100 + ln x stays positive while it falls towards -∞ too slowly to be called divergent
            assertThrows(ArithmeticException.class, () -> NumericLimit.rightLimit(x -> 100 + Math.log(x), 0));
        }

        @Test
        void limitAtALargePointUsesARelativeStep() {
            assertEquals(2e15, NumericLimit.limit(x -> 2 * x, 1e15), 1e15 * ALLOWED_ERROR);
        }
    }

    @Nested
    class RootsAtZero {

        @Test
        void functionsOfRootsOfXSettleAsAccuratelyAsSmoothOnes() {
            assertEquals(1, NumericLimit.rightLimit(x -> 1 + Math.sqrt(x), 0), ALLOWED_ERROR);
            assertEquals(2, NumericLimit.limit(x -> 2 + Math.cbrt(x), 0), ALLOWED_ERROR);
            assertEquals(3, NumericLimit.leftLimit(x -> 3 + Math.pow(-x, 0.25), 0), ALLOWED_ERROR);
            assertEquals(Math.PI / 2, NumericLimit.rightLimit(x -> Math.atan(1 / Math.sqrt(x)), 0), ALLOWED_ERROR);
        }

        @Test
        void theFirstEstimateStaysWhenTheFunctionCannotBeFollowedCloserToZero() {
            // not defined, elsewhere, or swinging nearer to 0 than the first estimate looks
            for (final DoubleUnaryOperator near : List.<DoubleUnaryOperator>of(
                    x -> Double.NaN, x -> 5, x -> Math.sin(1 / x))) {
                assertEquals(1, NumericLimit.rightLimit(
                        x -> x < 1e-20 ? near.applyAsDouble(x) : 1 + Math.sqrt(x), 0), 1e-5);
                assertThrows(ArithmeticException.class, () -> NumericLimit.rightLimit(
                        x -> x < 1e-20 ? near.applyAsDouble(x) : 1 + Math.pow(x, 0.25), 0));
            }
        }

        @Test
        void rootsAtOtherPointsKeepTheFirstEstimate() {
            assertEquals(1, NumericLimit.rightLimit(x -> 1 + Math.sqrt(x - 1), 1), 1e-5);
            assertThrows(ArithmeticException.class, () -> NumericLimit.rightLimit(x -> 1 + Math.pow(x - 1, 0.25), 1));
        }
    }
}
