package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link TrigonometricFunction#evaluate} at multiples of π/2: exact 0 and ±1 for
 * sin and cos, and the right-hand infinity at the asymptotes of tan, sec, csc and cot,
 * instead of the ~1e16 values that rounding in Math.PI used to give.
 */
public class TrigonometricSpecialAngleTests {

    private static final double HALF_PI = Math.PI / 2;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "u", "x");
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type) {
        return trig(type, polynomial(1, 0));
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder()
                .funcName("f")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    /** Exact equality, so 0.0 and -0.0 are told apart and 1e-16 is not 0. */
    private static void assertExactly(final double expected, final double actual, final String message) {
        assertEquals(Double.valueOf(expected), Double.valueOf(actual), message);
    }

    // ---------- sin and cos ----------

    @Nested
    class SineAndCosine {

        @ParameterizedTest
        @ValueSource(ints = {-8, -5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 5, 8, 101, -101})
        void exactValuesAtEveryMultipleOfHalfPi(final int k) {
            final double angle = k * HALF_PI;
            final int q = Math.floorMod(k, 4);
            final double[] sines = {0, 1, 0, -1};
            final double[] cosines = {1, 0, -1, 0};
            assertExactly(sines[q], trig(SINE).evaluate(angle), "sin(" + k + "π/2)");
            assertExactly(cosines[q], trig(COSINE).evaluate(angle), "cos(" + k + "π/2)");
        }

        @Test
        void commonlyWrittenAngles() {
            assertExactly(0.0, trig(SINE).evaluate(Math.PI), "sin π");
            assertExactly(0.0, trig(SINE).evaluate(2 * Math.PI), "sin 2π");
            assertExactly(0.0, trig(COSINE).evaluate(Math.PI / 2), "cos π/2");
            assertExactly(0.0, trig(COSINE).evaluate(3 * Math.PI / 2), "cos 3π/2");
            assertExactly(-1.0, trig(COSINE).evaluate(Math.PI), "cos π");
        }

        @Test
        void neverReturnsNegativeZero() {
            assertExactly(0.0, trig(SINE).evaluate(-Math.PI), "sin -π");
            assertExactly(0.0, trig(SINE).evaluate(-0.0), "sin -0");
            assertExactly(0.0, trig(COSINE).evaluate(-HALF_PI), "cos -π/2");
        }

        @Test
        void otherAnglesAreUnchanged() {
            for (final double x : new double[] {0.1, 1, Math.PI / 4, Math.PI / 3, 2.5, -7.3, 1e-300}) {
                assertExactly(Math.sin(x), trig(SINE).evaluate(x), "sin " + x);
                assertExactly(Math.cos(x), trig(COSINE).evaluate(x), "cos " + x);
            }
        }

        @Test
        void anglesAFewUlpsAwayAreNotSnapped() {
            // Only the nearest doubles to kπ/2 are treated as kπ/2
            final double nearPi = Math.PI + 8 * Math.ulp(Math.PI);
            assertExactly(Math.sin(nearPi), trig(SINE).evaluate(nearPi), "sin near π");
            assertTrue(trig(SINE).evaluate(nearPi) != 0);
        }
    }

    // ---------- tan and cot ----------

    @Nested
    class TangentAndCotangent {

        @Test
        void tangentIsZeroAtMultiplesOfPi() {
            for (final int k : new int[] {-3, -2, -1, 0, 1, 2, 3, 50}) {
                assertExactly(0.0, trig(TANGENT).evaluate(k * Math.PI), "tan " + k + "π");
            }
        }

        @Test
        void tangentAsymptotesGiveTheRightHandLimit() {
            // just right of π/2 + kπ, tan is very negative
            for (final int k : new int[] {-3, -2, -1, 0, 1, 2, 3, 50}) {
                assertExactly(Double.NEGATIVE_INFINITY, trig(TANGENT).evaluate(HALF_PI + k * Math.PI), "tan at π/2 + " + k + "π");
            }
        }

        @Test
        void cotangentIsZeroAtOddMultiplesOfHalfPi() {
            assertExactly(0.0, trig(COTANGENT).evaluate(HALF_PI), "cot π/2");
            assertExactly(0.0, trig(COTANGENT).evaluate(3 * HALF_PI), "cot 3π/2");
            assertExactly(0.0, trig(COTANGENT).evaluate(-HALF_PI), "cot -π/2");
        }

        @Test
        void cotangentAsymptotesGiveTheRightHandLimit() {
            // just right of kπ, cot is very positive
            for (final int k : new int[] {-3, -2, -1, 0, 1, 2, 3, 50}) {
                assertExactly(Double.POSITIVE_INFINITY, trig(COTANGENT).evaluate(k * Math.PI), "cot " + k + "π");
            }
        }
    }

    // ---------- sec and csc ----------

    @Nested
    class SecantAndCosecant {

        @Test
        void secantValuesWhereCosIsOne() {
            assertExactly(1.0, trig(SECANT).evaluate(0.0), "sec 0");
            assertExactly(-1.0, trig(SECANT).evaluate(Math.PI), "sec π");
        }

        @Test
        void secantAsymptotesGiveTheRightHandLimit() {
            // cos is negative just right of π/2 and positive just right of 3π/2
            assertExactly(Double.NEGATIVE_INFINITY, trig(SECANT).evaluate(HALF_PI), "sec π/2");
            assertExactly(Double.POSITIVE_INFINITY, trig(SECANT).evaluate(3 * HALF_PI), "sec 3π/2");
            assertExactly(Double.POSITIVE_INFINITY, trig(SECANT).evaluate(-HALF_PI), "sec -π/2");
        }

        @Test
        void cosecantValuesWhereSinIsOne() {
            assertExactly(1.0, trig(COSECANT).evaluate(HALF_PI), "csc π/2");
            assertExactly(-1.0, trig(COSECANT).evaluate(3 * HALF_PI), "csc 3π/2");
        }

        @Test
        void cosecantAsymptotesGiveTheRightHandLimit() {
            // sin is positive just right of 0 and 2π, negative just right of π
            assertExactly(Double.POSITIVE_INFINITY, trig(COSECANT).evaluate(0.0), "csc 0");
            assertExactly(Double.NEGATIVE_INFINITY, trig(COSECANT).evaluate(Math.PI), "csc π");
            assertExactly(Double.POSITIVE_INFINITY, trig(COSECANT).evaluate(2 * Math.PI), "csc 2π");
            assertExactly(Double.NEGATIVE_INFINITY, trig(COSECANT).evaluate(-Math.PI), "csc -π");
        }
    }

    // ---------- every type, and inner functions ----------

    @ParameterizedTest
    @EnumSource(TrigonometricFunctionType.class)
    void valuesJustRightOfEachQuarterTurnMatchTheConvention(final TrigonometricFunctionType type) {
        // A finite value a little to the right has the same sign as the value at the angle
        for (int k = -4; k <= 4; k++) {
            final double angle = k * HALF_PI;
            final double atAngle = trig(type).evaluate(angle);
            final double right = trig(type).evaluate(angle + 1e-6);
            if (Double.isInfinite(atAngle)) {
                assertEquals(Math.signum(atAngle), Math.signum(right), type + " at " + k + "π/2");
                assertTrue(Math.abs(right) > 1e5, type + " at " + k + "π/2");
            } else {
                assertEquals(atAngle, right, 1e-5, type + " at " + k + "π/2");
            }
        }
    }

    @Test
    void innerFunctionThatLandsOnAnAsymptote() {
        // tan(2x) at x = π/4 is at the asymptote π/2
        assertExactly(Double.NEGATIVE_INFINITY, trig(TANGENT, polynomial(2, 0)).evaluate(Math.PI / 4), "tan(2 · π/4)");
        // sin(x + π) at x = 0 is sin π
        assertExactly(0.0, trig(SINE, polynomial(1, Math.PI)).evaluate(0.0), "sin(0 + π)");
    }

    @ParameterizedTest
    @ValueSource(doubles = {1e9, 1e12, 1e20, -1e20, Double.MAX_VALUE})
    void hugeAnglesAreLeftToMath(final double x) {
        // At this size one ulp is wider than π/2, so no angle can be recognised as kπ/2
        for (final TrigonometricFunctionType type : TrigonometricFunctionType.values()) {
            final TrigonometricFunction f = trig(type);
            final double expected;
            switch (type) {
                case SINE: expected = Math.sin(x); break;
                case COSINE: expected = Math.cos(x); break;
                case TANGENT: expected = Math.tan(x); break;
                case SECANT: expected = 1 / Math.cos(x); break;
                case COSECANT: expected = 1 / Math.sin(x); break;
                default: expected = 1 / Math.tan(x);
            }
            assertExactly(expected, f.evaluate(x), type + " of " + x);
        }
    }

    @Test
    void nonFiniteAnglesStillGiveNaN() {
        for (final TrigonometricFunctionType type : TrigonometricFunctionType.values()) {
            assertTrue(Double.isNaN(trig(type).evaluate(Double.NaN)), type + " of NaN");
            assertTrue(Double.isNaN(trig(type).evaluate(Double.POSITIVE_INFINITY)), type + " of ∞");
        }
    }
}
