package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NumericIntegrationTests {

    /**
     * Largest difference allowed between expected and actual values in assertEquals.
     * Looser than the integrator's own default tolerance (1e-10) to leave room for rounding.
     */
    private static final double ALLOWED_ERROR = 1e-9;

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(PolynomialTerm.builder()
                    .coefficient(coefficientsHighToLow[i])
                    .varName("x")
                    .exponent(degree - i)
                    .build());
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    @Nested
    class SmoothFunctions {

        @Test
        void constantIntegratesToWidthTimesValue() {
            assertEquals(21.0, NumericIntegration.integrate(x -> 7.0, -1, 2), ALLOWED_ERROR);
        }

        @Test
        void zeroFunctionIntegratesToZero() {
            assertEquals(0.0, NumericIntegration.integrate(x -> 0.0, -100, 100), ALLOWED_ERROR);
        }

        @Test
        void linearFunction() {
            // ∫_0^4 (2x + 1) dx = x² + x |_0^4 = 20
            assertEquals(20.0, NumericIntegration.integrate(x -> 2 * x + 1, 0, 4), ALLOWED_ERROR);
        }

        @Test
        void cubicIsExactForSimpson() {
            // ∫_-1^3 x³ dx = (81 - 1) / 4 = 20
            assertEquals(20.0, NumericIntegration.integrate(x -> x * x * x, -1, 3), ALLOWED_ERROR);
        }

        @Test
        void highDegreePolynomial() {
            // ∫_0^1 x^9 dx = 1/10
            assertEquals(0.1, NumericIntegration.integrate(x -> Math.pow(x, 9), 0, 1), ALLOWED_ERROR);
        }

        @Test
        void sineOverHalfPeriod() {
            assertEquals(2.0, NumericIntegration.integrate(Math::sin, 0, Math.PI), ALLOWED_ERROR);
        }

        @Test
        void sineOverFullPeriodCancelsOut() {
            assertEquals(0.0, NumericIntegration.integrate(Math::sin, 0, 2 * Math.PI), ALLOWED_ERROR);
        }

        @Test
        void cosineOverQuarterPeriod() {
            assertEquals(1.0, NumericIntegration.integrate(Math::cos, 0, Math.PI / 2), ALLOWED_ERROR);
        }

        @Test
        void exponential() {
            assertEquals(Math.E - 1, NumericIntegration.integrate(Math::exp, 0, 1), ALLOWED_ERROR);
        }

        @Test
        void reciprocalAwayFromZeroGivesNaturalLog() {
            assertEquals(Math.log(10), NumericIntegration.integrate(x -> 1 / x, 1, 10), ALLOWED_ERROR);
        }

        @Test
        void reciprocalOnNegativeSide() {
            assertEquals(-Math.log(10), NumericIntegration.integrate(x -> 1 / x, -10, -1), ALLOWED_ERROR);
        }

        @Test
        void gaussianOverWideInterval() {
            // ∫_-10^10 e^(-x²) dx ≈ √π (tails beyond ±10 are below 1e-40)
            assertEquals(Math.sqrt(Math.PI), NumericIntegration.integrate(x -> Math.exp(-x * x), -10, 10), ALLOWED_ERROR);
        }

        @Test
        void quarterCircleGivesPiOverFour() {
            // ∫_0^1 √(1 - x²) dx = π/4, with an infinite slope at x = 1
            assertEquals(Math.PI / 4, NumericIntegration.integrate(x -> Math.sqrt(1 - x * x), 0, 1), 1e-8);
        }

        @Test
        void squareRootWithInfiniteSlopeAtZero() {
            // ∫_0^1 √x dx = 2/3
            assertEquals(2.0 / 3, NumericIntegration.integrate(Math::sqrt, 0, 1), 1e-8);
        }

        @Test
        void highlyOscillatingFunction() {
            // ∫_0^π sin(50x) dx = (1 - cos(50π)) / 50 = 0
            assertEquals(0.0, NumericIntegration.integrate(x -> Math.sin(50 * x), 0, Math.PI), ALLOWED_ERROR);
            // ∫_0^1 cos(40x) dx = sin(40) / 40
            assertEquals(Math.sin(40) / 40, NumericIntegration.integrate(x -> Math.cos(40 * x), 0, 1), ALLOWED_ERROR);
        }
    }

    @Nested
    class NonSmoothFunctions {

        @Test
        void absoluteValueKinkAtZero() {
            // ∫_-1^2 |x| dx = 1/2 + 2 = 2.5
            assertEquals(2.5, NumericIntegration.integrate(Math::abs, -1, 2), ALLOWED_ERROR);
        }

        @Test
        void stepFunctionJumpAtIrrationalPoint() {
            // Step from 0 to 1 at x = 1/√2: ∫_0^1 = 1 - 1/√2
            final double jump = 1 / Math.sqrt(2);
            final DoubleUnaryOperator step = x -> x < jump ? 0.0 : 1.0;
            assertEquals(1 - jump, NumericIntegration.integrate(step, 0, 1), 1e-9);
        }

        @Test
        void signFunctionIsOddSoSymmetricIntegralIsZero() {
            assertEquals(0.0, NumericIntegration.integrate(Math::signum, -3, 3), ALLOWED_ERROR);
        }

        @Test
        void floorFunctionWithSeveralJumps() {
            // ∫_0^3.5 floor(x) dx = 0 + 1 + 2 + 3 * 0.5 = 4.5
            assertEquals(4.5, NumericIntegration.integrate(Math::floor, 0, 3.5), 1e-9);
        }
    }

    @Nested
    class NarrowFeatures {

        @Test
        void narrowSpikeBetweenInitialSamplePointsIsFound() {
            // A tall, narrow bump centred at 0.3, which the first five sample points
            // (0, 0.25, 0.5, 0.75, 1) all miss. Its area is 1e-3 * √π.
            final DoubleUnaryOperator spike = x -> Math.exp(-Math.pow((x - 0.3) / 1e-3, 2));
            assertEquals(1e-3 * Math.sqrt(Math.PI), NumericIntegration.integrate(spike, 0, 1), 1e-9);
        }
    }

    @Nested
    class Bounds {

        @Test
        void equalBoundsGiveZero() {
            assertEquals(0.0, NumericIntegration.integrate(Math::exp, 3, 3));
        }

        @Test
        void equalBoundsGiveZeroEvenAtSingularity() {
            // Nothing is sampled when the interval is empty.
            assertEquals(0.0, NumericIntegration.integrate(x -> 1 / x, 0, 0));
        }

        @Test
        void reversedBoundsNegateTheResult() {
            final double forward = NumericIntegration.integrate(Math::exp, 0, 2);
            final double backward = NumericIntegration.integrate(Math::exp, 2, 0);
            assertEquals(-forward, backward, ALLOWED_ERROR);
            assertEquals(1 - Math.exp(2), backward, ALLOWED_ERROR);
        }

        @Test
        void intervalCanBeSplitIntoAdjacentPieces() {
            final DoubleUnaryOperator f = x -> x * Math.sin(x);
            final double whole = NumericIntegration.integrate(f, 0, 5);
            final double split = NumericIntegration.integrate(f, 0, 2) + NumericIntegration.integrate(f, 2, 5);
            assertEquals(whole, split, ALLOWED_ERROR);
        }

        @Test
        void veryNarrowInterval() {
            // ∫_1^(1+1e-9) x² dx ≈ 1e-9
            final double upper = 1 + 1e-9;
            final double w = upper - 1; // exact width actually used, after rounding
            // ((1 + w)³ - 1) / 3 expanded, to avoid cancellation
            final double expected = w + w * w + w * w * w / 3;
            assertEquals(expected, NumericIntegration.integrate(x -> x * x, 1, upper), 1e-20);
        }

        @Test
        void largeMagnitudeBounds() {
            // ∫_1e6^(1e6+2) 1 dx = 2
            assertEquals(2.0, NumericIntegration.integrate(x -> 1.0, 1e6, 1e6 + 2), ALLOWED_ERROR);
        }

        @Test
        void boundsNearMaxDoubleDoNotOverflowMidpoint() {
            final double a = Double.MAX_VALUE / 2;
            final double b = Double.MAX_VALUE;
            // Constant 0 keeps the result finite; we only check the midpoint does not overflow.
            assertEquals(0.0, NumericIntegration.integrate(x -> 0.0, a, b));
        }

        @Test
        void intervalTooWideToRepresentIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> NumericIntegration.integrate(x -> 0.0, -Double.MAX_VALUE, Double.MAX_VALUE));
        }

        @ParameterizedTest
        @CsvSource({
                "NaN, 1",
                "0, NaN",
                "-Infinity, 0",
                "0, Infinity",
                "-Infinity, Infinity",
        })
        void nonFiniteBoundsAreRejected(final double lower, final double upper) {
            assertThrows(IllegalArgumentException.class,
                    () -> NumericIntegration.integrate(Math::exp, lower, upper));
        }
    }

    @Nested
    class BadIntegrands {

        @Test
        void singularityInsideIntervalThrows() {
            // 1/x is infinite at the midpoint 0.
            assertThrows(ArithmeticException.class,
                    () -> NumericIntegration.integrate(x -> 1 / x, -1, 1));
        }

        @Test
        void singularityAtBoundThrows() {
            assertThrows(ArithmeticException.class,
                    () -> NumericIntegration.integrate(x -> 1 / Math.sqrt(x), 0, 1));
        }

        @Test
        void nanOutsideDomainThrows() {
            // log is NaN for negative x.
            assertThrows(ArithmeticException.class,
                    () -> NumericIntegration.integrate(Math::log, -1, 1));
        }

        @Test
        void nullIntegrandThrows() {
            assertThrows(NullPointerException.class,
                    () -> NumericIntegration.integrate((DoubleUnaryOperator) null, 0, 1));
        }

        @Test
        void nullFunctionThrows() {
            assertThrows(NullPointerException.class,
                    () -> NumericIntegration.integrate((UnivariateFunction) null, 0, 1));
        }

        @Test
        void exceptionFromIntegrandPropagates() {
            final DoubleUnaryOperator failing = x -> {
                throw new IllegalStateException("boom");
            };
            assertThrows(IllegalStateException.class, () -> NumericIntegration.integrate(failing, 0, 1));
        }
    }

    @Nested
    class Settings {

        @ParameterizedTest
        @ValueSource(doubles = {0.0, -1e-6, Double.NaN, Double.POSITIVE_INFINITY})
        void invalidToleranceIsRejected(final double tolerance) {
            assertThrows(IllegalArgumentException.class,
                    () -> NumericIntegration.integrate(Math::exp, 0, 1, tolerance, NumericIntegration.DEFAULT_MAX_DEPTH));
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, NumericIntegration.MIN_DEPTH - 1})
        void maxDepthBelowMinimumIsRejected(final int maxDepth) {
            assertThrows(IllegalArgumentException.class,
                    () -> NumericIntegration.integrate(Math::exp, 0, 1, NumericIntegration.DEFAULT_TOLERANCE, maxDepth));
        }

        @Test
        void minimumDepthIsAccepted() {
            assertEquals(Math.E - 1,
                    NumericIntegration.integrate(Math::exp, 0, 1, 1e-6, NumericIntegration.MIN_DEPTH), 1e-6);
        }

        @ParameterizedTest
        @ValueSource(doubles = {1e-3, 1e-6, 1e-9, 1e-12})
        void resultIsWithinRequestedTolerance(final double tolerance) {
            final double result = NumericIntegration.integrate(Math::exp, 0, 3, tolerance, NumericIntegration.DEFAULT_MAX_DEPTH);
            assertEquals(Math.exp(3) - 1, result, tolerance);
        }

        @Test
        void looserToleranceUsesFewerEvaluations() {
            final AtomicInteger loose = new AtomicInteger();
            final AtomicInteger tight = new AtomicInteger();
            NumericIntegration.integrate(x -> { loose.incrementAndGet(); return Math.exp(x); }, 0, 5, 1e-3, 50);
            NumericIntegration.integrate(x -> { tight.incrementAndGet(); return Math.exp(x); }, 0, 5, 1e-12, 50);
            assertTrue(loose.get() < tight.get(),
                    "expected fewer evaluations for loose tolerance: " + loose.get() + " vs " + tight.get());
        }

        @Test
        void evaluationCountIsBoundedForJumpDiscontinuity() {
            // Only the piece containing the jump keeps splitting, so the cost grows
            // linearly with maxDepth instead of exponentially.
            final AtomicInteger calls = new AtomicInteger();
            NumericIntegration.integrate(x -> { calls.incrementAndGet(); return x < 0.3 ? 0.0 : 1.0; }, 0, 1);
            assertTrue(calls.get() < 1_000, "too many evaluations: " + calls.get());
        }

        @Test
        void defaultsAreSensible() {
            assertEquals(1e-10, NumericIntegration.DEFAULT_TOLERANCE);
            assertEquals(50, NumericIntegration.DEFAULT_MAX_DEPTH);
            assertTrue(NumericIntegration.MIN_DEPTH >= 1);
        }
    }

    @Nested
    class LibraryFunctions {

        @Test
        void polynomialFunctionModel() {
            // p(x) = 3x² - 2x + 5
            final PolynomialFunction p = polynomial(3, -2, 5);
            // [x³ - x² + 5x] from -2 to 4 = (64 - 16 + 20) - (-8 - 4 - 10) = 90
            assertEquals(90.0, NumericIntegration.integrate(p, -2, 4), ALLOWED_ERROR);
        }

        @Test
        void polynomialWithReversedBounds() {
            final PolynomialFunction p = polynomial(1, 0, 0); // x²
            assertEquals(-9.0, NumericIntegration.integrate(p, 3, 0), ALLOWED_ERROR);
        }

        @Test
        void sineFunctionModel() {
            final TrigonometricFunction sin = TrigonometricFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)) // x
                    .build();
            assertEquals(2.0, NumericIntegration.integrate(sin, 0, Math.PI), ALLOWED_ERROR);
        }

        @Test
        void cosineOfScaledArgument() {
            final TrigonometricFunction cos = TrigonometricFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.COSINE)
                    .innerFunction(polynomial(2, 0)) // 2x
                    .build();
            // ∫_0^1 cos(2x) dx = sin(2) / 2
            assertEquals(Math.sin(2) / 2, NumericIntegration.integrate(cos, 0, 1), ALLOWED_ERROR);
        }

        @Test
        void absoluteValueFunctionModel() {
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .innerFunction(polynomial(1, -1)) // |x - 1|
                    .build();
            // ∫_-1^3 |x - 1| dx = 2 + 2 = 4
            assertEquals(4.0, NumericIntegration.integrate(abs, -1, 3), ALLOWED_ERROR);
        }
    }

    @Nested
    class IntervalsTooNarrowToSplit {

        /** Intervals a few doubles wide, each making a different one of the split points collide. */
        @ParameterizedTest
        @CsvSource({
                "0.9999999999999991, 0.9999999999999992",
                "0.9999999999999992, 0.9999999999999993",
                "0.9999999999999991, 0.9999999999999994",
                "0.9999999999999999, 1.0000000000000004"
        })
        void integralOfXIsWidthTimesMidpoint(final double lower, final double upper) {
            final double expected = (upper - lower) * (lower + upper) / 2;
            assertEquals(expected, NumericIntegration.integrate(x -> x, lower, upper), Math.abs(expected) * 1e-9);
        }
    }

    @Nested
    class DepthLimit {

        @Test
        void stopsSplittingAtMaxDepth() {
            final AtomicInteger evaluations = new AtomicInteger();
            final DoubleUnaryOperator step = x -> {
                evaluations.incrementAndGet();
                return x < Math.PI / 4 ? 0 : 1;
            };
            final double result = NumericIntegration.integrate(step, 0, 1, 1e-300, NumericIntegration.MIN_DEPTH);
            // a tree of depth 4 has at most 2^5 - 1 nodes, each sampling 2 points, plus the 3 first samples
            assertTrue(evaluations.get() <= 3 + 2 * 31);
            assertEquals(1 - Math.PI / 4, result, 0.1);
        }
    }

    // A large integral stops once each piece is accurate relative to its own size, so it needs a
    // number of evaluations like a small one's, and is still accurate to about 13 digits.
    @Nested
    public class LargeIntegrals {

        @ParameterizedTest
        @ValueSource(doubles = {1, 1e6, 1e12, 1e30})
        public void scaledCubeTakesAboutAsLongAtAnySize(final double scale) {
            final AtomicInteger evaluations = new AtomicInteger();
            final double result = NumericIntegration.integrate(x -> {
                evaluations.incrementAndGet();
                return scale * x * x * x * x * x * x;
            }, 0, 2 * Math.PI);
            final double exact = scale * Math.pow(2 * Math.PI, 7) / 7;
            assertEquals(exact, result, 1e-12 * exact);
            assertTrue(evaluations.get() < 20_000, "evaluations: " + evaluations.get());
        }

        @Test
        public void smallIntegralsStillUseTheAbsoluteTolerance() {
            final double result = NumericIntegration.integrate(x -> 1e-6 * Math.sin(x) * Math.sin(x), 0, Math.PI);
            assertEquals(1e-6 * Math.PI / 2, result, 1e-15);
        }
    }
}
