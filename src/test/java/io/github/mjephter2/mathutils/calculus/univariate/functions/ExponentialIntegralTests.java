package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.OptionalDouble;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ExponentialFunction#integral()} with a linear exponent ax + b,
 * and for the {@link PolynomialFunction#linearSlope(UnivariateFunction)} helper it shares with
 * {@link TrigonometricFunction#integral()}.
 */
public class ExponentialIntegralTests {

    /** Largest relative difference allowed between expected and actual values. */
    private static final double ALLOWED_ERROR = 1e-12;

    private static final double[] POINTS = {-2.5, -1, -0.3, 0, 0.4, 1, 2.2, 3};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "u", "x");
    }

    private static ExponentialFunction exp(final double base, final UnivariateFunction exponent) {
        return ExponentialFunction.builder()
                .funcName("f")
                .varName("x")
                .base(base)
                .exponent(exponent)
                .build();
    }

    private static void assertValues(final UnivariateFunction function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            final double want = expected.applyAsDouble(x);
            assertEquals(want, function.evaluate(x), ALLOWED_ERROR * Math.max(1, Math.abs(want)), "at x = " + x);
        }
    }

    // ---------- closed forms ----------

    @Nested
    class ClosedForms {

        @Test
        void naturalExponentialIsItsOwnAntiderivative() {
            assertValues(exp(Math.E, polynomial(1, 0)).integral(), Math::exp);
        }

        @Test
        void naturalExponentialOfAScaledX() {
            // ∫e^(3x) = e^(3x) / 3
            assertValues(exp(Math.E, polynomial(3, 0)).integral(), x -> Math.exp(3 * x) / 3);
        }

        @Test
        void naturalExponentialWithANegativeSlopeAndAnOffset() {
            // ∫e^(-2x + 1) = -e^(-2x + 1) / 2
            assertValues(exp(Math.E, polynomial(-2, 1)).integral(), x -> -Math.exp(-2 * x + 1) / 2);
        }

        @ParameterizedTest
        @ValueSource(doubles = {2, 10, 0.5, 3.7})
        void otherBases(final double base) {
            // ∫b^x = b^x / ln b; base 0.5 gives a negative antiderivative
            assertValues(exp(base, polynomial(1, 0)).integral(), x -> Math.pow(base, x) / Math.log(base));
        }

        @Test
        void baseTwoOfALinearExponent() {
            // ∫2^(3x - 1) = 2^(3x - 1) / (3 ln 2)
            assertValues(exp(2, polynomial(3, -1)).integral(), x -> Math.pow(2, 3 * x - 1) / (3 * Math.log(2)));
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.5, 2, Math.E, 10})
        void derivativeOfTheAntiderivativeIsTheFunction(final double base) {
            final ExponentialFunction f = exp(base, polynomial(0.7, -0.4));
            final UnivariateFunction antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-6 * Math.max(1, f.evaluate(x)), "at x = " + x);
            }
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.5, 2, Math.E, 10})
        void antiderivativeGivesTheDefiniteIntegral(final double base) {
            final ExponentialFunction f = exp(base, polynomial(0.7, -0.4));
            final UnivariateFunction antiderivative = f.integral();
            final double exact = antiderivative.evaluate(2.0) - antiderivative.evaluate(-1.0);
            assertEquals(NumericIntegration.integrate(f, -1.0, 2.0), exact, 1e-8);
        }

        @Test
        void antiderivativeIsACompositeNamedAfterTheFunction() {
            final UnivariateFunction antiderivative = exp(Math.E, polynomial(2, 0)).integral();
            assertInstanceOf(CompositeFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final ExponentialFunction f = exp(2, polynomial(1, 1));
            final String before = f.printFunc();
            f.integral();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> Math.pow(2, x + 1));
        }
    }

    // ---------- constant functions ----------

    @Nested
    class Constants {

        @Test
        void constantPolynomialExponentGivesALinearAntiderivative() {
            // 2^3 = 8, so ∫8 = 8x
            final UnivariateFunction antiderivative = exp(2, PolynomialFunction.constant(3, "c", "x")).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(((PolynomialFunction) antiderivative).isIndefiniteIntegral());
            assertValues(antiderivative, x -> 8 * x);
        }

        @Test
        void constantFunctionExponent() {
            final ConstantFunction two = ConstantFunction.builder().funcName("c").value(2).build();
            assertValues(exp(Math.E, two).integral(), x -> Math.exp(2) * x);
        }

        @Test
        void baseOneIsTheConstantOne() {
            // 1^(3x + 2) = 1, so ∫ = x; dividing by ln 1 = 0 would give infinity
            assertValues(exp(1, polynomial(3, 2)).integral(), x -> x);
        }
    }

    // ---------- unsupported cases ----------

    @Nested
    class Unsupported {

        @Test
        void quadraticExponentThrows() {
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> exp(Math.E, polynomial(1, 0, 0)).integral());
            assertTrue(e.getMessage().contains("linear exponent"));
        }

        @Test
        void nonPolynomialExponentThrows() {
            final TrigonometricFunction sine = TrigonometricFunction.builder()
                    .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> exp(Math.E, sine).integral());
        }

        @ParameterizedTest
        @ValueSource(doubles = {0, -2, Double.NaN})
        void nonPositiveBaseThrows(final double base) {
            assertThrows(ArithmeticException.class, () -> exp(base, polynomial(1, 0)).integral());
        }

        @Test
        void definiteIntegralOfAQuadraticExponentStillUsesTheNumericFallback() {
            // ∫_0^1 e^(-x²) dx = (√π / 2) erf(1) ≈ 0.7468241328
            assertEquals(0.7468241328124271, exp(Math.E, polynomial(-1, 0, 0)).integral(0.0, 1.0), 1e-9);
        }
    }

    // ---------- PolynomialFunction.linearSlope ----------

    @Nested
    class LinearSlope {

        @Test
        void slopeOfALinearPolynomial() {
            assertEquals(OptionalDouble.of(3), PolynomialFunction.linearSlope(polynomial(3, -1)));
            assertEquals(OptionalDouble.of(-0.5), PolynomialFunction.linearSlope(polynomial(-0.5, 0)));
        }

        @Test
        void slopeOfAConstantIsZero() {
            assertEquals(OptionalDouble.of(0), PolynomialFunction.linearSlope(PolynomialFunction.constant(4, "c", "x")));
            assertEquals(OptionalDouble.of(0), PolynomialFunction.linearSlope(new PolynomialFunction(new LinkedList<>(), "z", "x")));
            assertEquals(OptionalDouble.of(0), PolynomialFunction.linearSlope(ConstantFunction.builder().value(4).build()));
        }

        @Test
        void noSlopeForANonLinearFunction() {
            assertTrue(PolynomialFunction.linearSlope(polynomial(1, 0, 0)).isEmpty());
            assertTrue(PolynomialFunction.linearSlope(exp(Math.E, polynomial(1, 0))).isEmpty());
            assertTrue(PolynomialFunction.linearSlope(null).isEmpty());
        }
    }
}
