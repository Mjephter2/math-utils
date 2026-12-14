package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link TrigonometricFunction#integral()} with a linear inner function ax + b.
 */
public class TrigonometricIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /**
     * Points in [0.15, 0.6], where every inner function used below (x, 2x + 0.3, -x + 0.5, x/2)
     * stays strictly between 0 and π/2, away from every asymptote.
     */
    private static final double[] POINTS = {0.15, 0.3, 0.45, 0.6};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "u", "x");
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder()
                .funcName("f")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static void assertValues(final Function function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    // ---------- closed forms with inner x ----------

    @Nested
    class InnerX {

        @Test
        void sine() {
            assertValues(trig(SINE, polynomial(1, 0)).integral(), x -> -Math.cos(x));
        }

        @Test
        void cosine() {
            assertValues(trig(COSINE, polynomial(1, 0)).integral(), Math::sin);
        }

        @Test
        void tangent() {
            assertValues(trig(TANGENT, polynomial(1, 0)).integral(), x -> -Math.log(Math.abs(Math.cos(x))));
        }

        @Test
        void secant() {
            assertValues(trig(SECANT, polynomial(1, 0)).integral(),
                    x -> Math.log(Math.abs(1 / Math.cos(x) + Math.tan(x))));
        }

        @Test
        void cosecant() {
            assertValues(trig(COSECANT, polynomial(1, 0)).integral(),
                    x -> -Math.log(Math.abs(1 / Math.sin(x) + 1 / Math.tan(x))));
        }

        @Test
        void cotangent() {
            assertValues(trig(COTANGENT, polynomial(1, 0)).integral(), x -> Math.log(Math.abs(Math.sin(x))));
        }
    }

    // ---------- linear inner functions ----------

    @Nested
    class LinearInner {

        @Test
        void sineOfTwoXPlusAThird() {
            // ∫sin(2x + 0.3) = -cos(2x + 0.3) / 2
            assertValues(trig(SINE, polynomial(2, 0.3)).integral(), x -> -Math.cos(2 * x + 0.3) / 2);
        }

        @Test
        void cosineWithANegativeSlope() {
            // ∫cos(-x + 0.5) = -sin(-x + 0.5)
            assertValues(trig(COSINE, polynomial(-1, 0.5)).integral(), x -> -Math.sin(-x + 0.5));
        }

        @Test
        void tangentOfHalfX() {
            // ∫tan(x/2) = -2 ln|cos(x/2)|
            assertValues(trig(TANGENT, polynomial(0.5, 0)).integral(), x -> -2 * Math.log(Math.abs(Math.cos(x / 2))));
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void derivativeOfTheAntiderivativeIsTheFunction(final TrigonometricFunctionType type) {
            // Central difference of F, for every type and the inner function 2x + 0.3
            final TrigonometricFunction f = trig(type, polynomial(2, 0.3));
            final Function antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(f.evaluate(x))), type + " at x = " + x);
            }
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void antiderivativeGivesTheDefiniteIntegral(final TrigonometricFunctionType type) {
            // F(b) - F(a) matches adaptive Simpson on [0.15, 0.6], where nothing is singular
            final TrigonometricFunction f = trig(type, polynomial(2, 0.3));
            final Function antiderivative = f.integral();
            final double exact = antiderivative.evaluate(0.6) - antiderivative.evaluate(0.15);
            assertEquals(NumericIntegration.integrate(f, 0.15, 0.6), exact, 1e-8, type.toString());
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void antiderivativeIsNamedAfterTheFunction(final TrigonometricFunctionType type) {
            final Function antiderivative = trig(type, polynomial(3, 1)).integral();
            assertEquals("∫f", antiderivative.getFuncName());
        }
    }

    // ---------- constant inner functions ----------

    @Nested
    class ConstantInner {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void constantPolynomialInnerGivesALinearAntiderivative(final TrigonometricFunctionType type) {
            // f(x) = trig(0.4) is a constant k, so ∫f = kx
            final TrigonometricFunction f = trig(type, PolynomialFunction.constant(0.4, "c", "x"));
            final double k = f.evaluate(0.0);
            final Function antiderivative = f.integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(((PolynomialFunction) antiderivative).isIndefiniteIntegral());
            assertValues(antiderivative, x -> k * x);
        }

        @Test
        void constantFunctionInner() {
            final ConstantFunction c = ConstantFunction.builder().funcName("c").value(Math.PI / 6).build();
            assertValues(trig(SINE, c).integral(), x -> 0.5 * x);
        }

        @Test
        void zeroPolynomialInnerIsTheConstantFZero() {
            final PolynomialFunction zero = new PolynomialFunction(new LinkedList<>(), "z", "x");
            assertValues(trig(COSINE, zero).integral(), x -> x);
            assertValues(trig(SINE, zero).integral(), x -> 0);
        }
    }

    // ---------- unsupported inner functions ----------

    @Nested
    class Unsupported {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void quadraticInnerThrows(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, polynomial(1, 0, 0));
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class, f::integral);
            assertTrue(e.getMessage().contains("linear inner function"));
        }

        @Test
        void nonPolynomialInnerThrows() {
            final TrigonometricFunction f = trig(SINE, trig(COSINE, polynomial(1, 0)));
            assertThrows(UnsupportedOperationException.class, f::integral);
        }

        @Test
        void definiteIntegralOfANonLinearInnerStillUsesTheNumericFallback() {
            // ∫_0^1 sin(x²) dx ≈ 0.3102683017
            assertEquals(0.3102683017233811, trig(SINE, polynomial(1, 0, 0)).integral(0.0, 1.0), 1e-9);
        }
    }
}
