package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LogFunction#integral()} with a linear body ax + b:
 * ∫log_b(u) = (u ln u - u) / (a ln b).
 */
public class LogIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

    /** Points where every body used below (x, 2x + 1, -x + 4, 0.5x + 3) is positive. */
    private static final double[] POINTS = {0.2, 0.5, 1, 1.7, 2.5, 3.2};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "u", "x");
    }

    private static LogFunction log(final double base, final UnivariateFunction body) {
        return LogFunction.builder()
                .funcName("f")
                .varName("x")
                .base(base)
                .body(body)
                .build();
    }

    private static NaturalLogFunction ln(final UnivariateFunction body) {
        return new NaturalLogFunction("f", "x", body);
    }

    private static void assertValues(final UnivariateFunction function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    // ---------- closed forms ----------

    @Nested
    class ClosedForms {

        @Test
        void naturalLogOfX() {
            // ∫ln x = x ln x - x
            assertValues(ln(polynomial(1, 0)).integral(), x -> x * Math.log(x) - x);
        }

        @Test
        void logBaseEMatchesNaturalLog() {
            assertValues(log(Math.E, polynomial(1, 0)).integral(), x -> x * Math.log(x) - x);
        }

        @ParameterizedTest
        @ValueSource(doubles = {2, 10, 0.5, 3.7})
        void otherBases(final double base) {
            // ∫log_b x = (x ln x - x) / ln b
            assertValues(log(base, polynomial(1, 0)).integral(), x -> (x * Math.log(x) - x) / Math.log(base));
        }

        @Test
        void naturalLogOfALinearBody() {
            // ∫ln(2x + 1) = ((2x + 1) ln(2x + 1) - (2x + 1)) / 2
            assertValues(ln(polynomial(2, 1)).integral(), x -> ((2 * x + 1) * Math.log(2 * x + 1) - (2 * x + 1)) / 2);
        }

        @Test
        void negativeSlope() {
            // ∫ln(-x + 4) = -((4 - x) ln(4 - x) - (4 - x))
            assertValues(ln(polynomial(-1, 4)).integral(), x -> -((4 - x) * Math.log(4 - x) - (4 - x)));
        }

        @Test
        void logBase10OfALinearBody() {
            // ∫log₁₀(0.5x + 3) = (u ln u - u) / (0.5 ln 10)
            assertValues(log(10, polynomial(0.5, 3)).integral(), x -> {
                final double u = 0.5 * x + 3;
                return (u * Math.log(u) - u) / (0.5 * Math.log(10));
            });
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.5, 2, Math.E, 10})
        void derivativeOfTheAntiderivativeIsTheFunction(final double base) {
            final LogFunction f = log(base, polynomial(2, 1));
            final UnivariateFunction antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-6, "at x = " + x);
            }
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.5, 2, Math.E, 10})
        void antiderivativeGivesTheDefiniteIntegral(final double base) {
            final LogFunction f = log(base, polynomial(2, 1));
            final UnivariateFunction antiderivative = f.integral();
            final double exact = antiderivative.evaluate(3.0) - antiderivative.evaluate(0.5);
            assertEquals(NumericIntegration.integrate(f, 0.5, 3.0), exact, 1e-8);
        }

        @Test
        void antiderivativeIsASumNamedAfterTheFunction() {
            final UnivariateFunction antiderivative = ln(polynomial(1, 0)).integral();
            assertInstanceOf(ComplexFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void outsideTheDomainTheAntiderivativeIsNaN() {
            // ln x is undefined for x < 0, and so is x ln x - x
            assertTrue(Double.isNaN(ln(polynomial(1, 0)).integral().evaluate(-1.0)));
        }

        @Test
        void originalFunctionIsUnchanged() {
            final LogFunction f = log(2, polynomial(2, 1));
            final String before = f.printFunc();
            f.integral();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> Math.log(2 * x + 1) / Math.log(2));
        }
    }

    // ---------- constant bodies ----------

    @Nested
    class Constants {

        @Test
        void constantPolynomialBodyGivesALinearAntiderivative() {
            // log₂(8) = 3, so ∫ = 3x
            final UnivariateFunction antiderivative = log(2, PolynomialFunction.constant(8, "c", "x")).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(((PolynomialFunction) antiderivative).isIndefiniteIntegral());
            assertValues(antiderivative, x -> 3 * x);
        }

        @Test
        void constantFunctionBody() {
            final ConstantFunction e = ConstantFunction.builder().funcName("c").value(Math.E).build();
            assertValues(ln(e).integral(), x -> x);
        }
    }

    // ---------- unsupported cases ----------

    @Nested
    class Unsupported {

        @Test
        void quadraticBodyThrows() {
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> ln(polynomial(1, 0, 1)).integral());
            assertTrue(e.getMessage().contains("linear body"));
        }

        @Test
        void nonPolynomialBodyThrows() {
            assertThrows(UnsupportedOperationException.class, () -> ln(ln(polynomial(1, 0))).integral());
        }

        @ParameterizedTest
        @ValueSource(doubles = {1, 0, -3, Double.NaN})
        void invalidBaseThrows(final double base) {
            assertThrows(ArithmeticException.class, () -> log(base, polynomial(1, 0)).integral());
        }

        @Test
        void definiteIntegralOfAQuadraticBodyStillUsesTheNumericFallback() {
            // ∫_0^1 ln(x² + 1) dx = ln 2 - 2 + π/2
            assertEquals(Math.log(2) - 2 + Math.PI / 2, ln(polynomial(1, 0, 1)).integral(0.0, 1.0), 1e-9);
        }
    }
}
