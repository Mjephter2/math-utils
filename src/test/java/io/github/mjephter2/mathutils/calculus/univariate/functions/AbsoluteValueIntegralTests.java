package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link AbsoluteValueFunction#integral()} with a linear inner function ax + b:
 * ∫|g| = g·|g| / (2a).
 */
public class AbsoluteValueIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

    /** Points on both sides of the corners of every inner function used below. */
    private static final double[] POINTS = {-3, -1.5, -0.5, 0, 0.25, 1, 2, 3.5};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "g", "x");
    }

    private static AbsoluteValueFunction abs(final UnivariateFunction inner) {
        return AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(inner)
                .build();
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
        void absOfX() {
            // ∫|x| = x|x| / 2
            assertValues(abs(polynomial(1, 0)).integral(), x -> x * Math.abs(x) / 2);
        }

        @Test
        void absOfMinusX() {
            // |-x| = |x|, and (-x)|-x| / (2 · -1) = x|x| / 2
            assertValues(abs(polynomial(-1, 0)).integral(), x -> x * Math.abs(x) / 2);
        }

        @Test
        void absOfALinearFunctionWithAnOffset() {
            // ∫|2x - 1| = (2x - 1)|2x - 1| / 4
            assertValues(abs(polynomial(2, -1)).integral(), x -> (2 * x - 1) * Math.abs(2 * x - 1) / 4);
        }

        @Test
        void absOfADecreasingLinearFunction() {
            // ∫|-3x + 2| = (-3x + 2)|-3x + 2| / -6
            assertValues(abs(polynomial(-3, 2)).integral(), x -> (-3 * x + 2) * Math.abs(-3 * x + 2) / -6);
        }

        @Test
        void antiderivativeIsZeroAtTheCorner() {
            // g|g| / (2a) is 0 where g = 0
            assertEquals(0.0, abs(polynomial(2, -1)).integral().evaluate(0.5), 0.0);
        }

        @ParameterizedTest
        @CsvSource({"1, 0", "-1, 0", "2, -1", "-3, 2", "0.5, 1.5"})
        void derivativeOfTheAntiderivativeIsTheFunction(final double a, final double b) {
            // The central difference of F equals |ax + b|, on both sides of the corner and at it
            final AbsoluteValueFunction f = abs(polynomial(a, b));
            final UnivariateFunction antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-6, "at x = " + x);
            }
        }

        @ParameterizedTest
        @CsvSource({"1, 0, -2, 3", "2, -1, -1, 1", "-3, 2, 0, 2", "1, 5, 0, 1", "1, -5, 0, 1"})
        void antiderivativeGivesTheDefiniteIntegralAcrossTheCorner(
                final double a, final double b, final double lower, final double upper) {
            final AbsoluteValueFunction f = abs(polynomial(a, b));
            final UnivariateFunction antiderivative = f.integral();
            final double exact = antiderivative.evaluate(upper) - antiderivative.evaluate(lower);
            assertEquals(NumericIntegration.integrate(f, lower, upper), exact, 1e-8);
        }

        @Test
        void areaUnderAbsOfXFromMinusOneToOneIsOne() {
            final UnivariateFunction antiderivative = abs(polynomial(1, 0)).integral();
            assertEquals(1.0, antiderivative.evaluate(1.0) - antiderivative.evaluate(-1.0), ALLOWED_ERROR);
        }

        @Test
        void antiderivativeIsACompositeNamedAfterTheFunction() {
            final UnivariateFunction antiderivative = abs(polynomial(1, 0)).integral();
            assertInstanceOf(CompositeFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final AbsoluteValueFunction f = abs(polynomial(2, -1));
            final String before = f.printFunc();
            f.integral();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> Math.abs(2 * x - 1));
        }
    }

    // ---------- constant inner functions ----------

    @Nested
    class Constants {

        @ParameterizedTest
        @ValueSource(doubles = {-4, 0, 2.5})
        void constantPolynomialInnerGivesALinearAntiderivative(final double value) {
            final UnivariateFunction antiderivative = abs(PolynomialFunction.constant(value, "c", "x")).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(((PolynomialFunction) antiderivative).isIndefiniteIntegral());
            assertValues(antiderivative, x -> Math.abs(value) * x);
        }

        @Test
        void constantFunctionInner() {
            final ConstantFunction minusThree = ConstantFunction.builder().funcName("c").value(-3).build();
            assertValues(abs(minusThree).integral(), x -> 3 * x);
        }
    }

    // ---------- unsupported cases ----------

    @Nested
    class Unsupported {

        @Test
        void quadraticInnerThrows() {
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> abs(polynomial(1, 0, -4)).integral());
            assertTrue(e.getMessage().contains("linear inner function"));
        }

        @Test
        void nonPolynomialInnerThrows() {
            final TrigonometricFunction sine = TrigonometricFunction.builder()
                    .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> abs(sine).integral());
        }

        @Test
        void definiteIntegralOfANonLinearInnerStillUsesTheNumericFallback() {
            // ∫_-3^3 |x² - 4| dx = 2 (∫_0^2 (4 - x²) + ∫_2^3 (x² - 4)) = 2 (16/3 + 7/3) = 46/3
            assertEquals(46.0 / 3, abs(polynomial(1, 0, -4)).integral(-3.0, 3.0), 1e-8);
        }
    }
}
