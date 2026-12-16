package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link RationalFunction#integral()} with a polynomial numerator P and a linear
 * denominator ax + b: ∫P / (ax + b) = (1/a)·∫Q + (P(r) / a)·ln|ax + b|, where r = -b/a and
 * P = (x - r)·Q + P(r).
 */
public class RationalIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

    /** Points away from every denominator root used below (0, ±0.5, ±1, 2, -3, -4). */
    private static final double[] POINTS = {-5, -3.5, -2.5, -1.5, -0.75, -0.25, 0.25, 0.75, 1.5, 3, 6};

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

    private static RationalFunction ratio(final Function numerator, final Function denominator) {
        return RationalFunction.builder()
                .funcName("f")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    private static void assertValues(final Function function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    private static double ln(final double value) {
        return Math.log(Math.abs(value));
    }

    // ---------- closed forms ----------

    @Nested
    class ClosedForms {

        @Test
        void oneOverX() {
            // ∫1/x = ln|x|
            assertValues(ratio(polynomial(1), polynomial(1, 0)).integral(), x -> ln(x));
        }

        @Test
        void oneOverALinearDenominator() {
            // ∫1/(2x - 1) = (1/2) ln|2x - 1|
            assertValues(ratio(polynomial(1), polynomial(2, -1)).integral(), x -> ln(2 * x - 1) / 2);
        }

        @Test
        void constantOverADecreasingDenominator() {
            // ∫3/(2 - x) = -3 ln|2 - x|
            assertValues(ratio(polynomial(3), polynomial(-1, 2)).integral(), x -> -3 * ln(2 - x));
        }

        @Test
        void constantFunctionNumerator() {
            // ∫5/(x + 4) = 5 ln|x + 4|
            assertValues(ratio(new ConstantFunction("c", 5.0, false), polynomial(1, 4)).integral(), x -> 5 * ln(x + 4));
        }

        @Test
        void linearOverLinear() {
            // (x + 1)/(x - 1) = 1 + 2/(x - 1), so ∫ = x + 2 ln|x - 1|
            assertValues(ratio(polynomial(1, 1), polynomial(1, -1)).integral(), x -> x + 2 * ln(x - 1));
        }

        @Test
        void quadraticOverLinear() {
            // x²/(x + 1) = x - 1 + 1/(x + 1), so ∫ = x²/2 - x + ln|x + 1|
            assertValues(ratio(polynomial(1, 0, 0), polynomial(1, 1)).integral(), x -> x * x / 2 - x + ln(x + 1));
        }

        @Test
        void cubicOverLinearWithASlope() {
            // (2x³ - 3x + 5)/(2x + 4): r = -2, P = (x + 2)(2x² - 4x + 5) - 5,
            // so ∫ = (1/2)(2x³/3 - 2x² + 5x) - (5/2) ln|2x + 4|
            assertValues(ratio(polynomial(2, 0, -3, 5), polynomial(2, 4)).integral(),
                    x -> (2 * x * x * x / 3 - 2 * x * x + 5 * x) / 2 - 2.5 * ln(2 * x + 4));
        }

        @Test
        void exactDivisionHasNoLogTerm() {
            // (x² - 1)/(x - 1) = x + 1, so ∫ = x²/2 + x
            final Function antiderivative = ratio(polynomial(1, 0, -1), polynomial(1, -1)).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(antiderivative.isIndefiniteIntegral());
            assertValues(antiderivative, x -> x * x / 2 + x);
        }

        @ParameterizedTest(name = "({0}x³ + {1}x² + {2}x + {3}) / ({4}x + {5})")
        @CsvSource({
                "0, 0, 0, 1, 1, 0",
                "0, 0, 1, 0, 1, 1",
                "0, 1, -2, 3, 2, -1",
                "1, 0, 0, -1, -1, 2",
                "-2, 3, 0.5, 4, 3, 12",
                "0, 0, 0, -7, 0.5, 0.25",
        })
        void derivativeOfTheAntiderivativeIsTheFunction(
                final double c3, final double c2, final double c1, final double c0, final double a, final double b) {
            final RationalFunction f = ratio(polynomial(c3, c2, c1, c0), polynomial(a, b));
            final Function antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(f.evaluate(x))), "at x = " + x);
            }
        }

        @ParameterizedTest(name = "∫ from {6} to {7}")
        @CsvSource({
                "0, 0, 0, 1, 1, 0, 1, 5",
                "0, 0, 0, 1, 1, 0, -5, -1",
                "0, 1, 0, 0, 1, 1, 0, 3",
                "1, 0, -3, 5, 2, 4, -1, 2",
                "0, 0, 2, -1, -1, 2, 2.5, 6",
        })
        void antiderivativeGivesTheDefiniteIntegral(final double c3, final double c2, final double c1, final double c0,
                                                    final double a, final double b, final double lower, final double upper) {
            final RationalFunction f = ratio(polynomial(c3, c2, c1, c0), polynomial(a, b));
            final Function antiderivative = f.integral();
            final double exact = antiderivative.evaluate(upper) - antiderivative.evaluate(lower);
            assertEquals(NumericIntegration.integrate(f, lower, upper), exact, 1e-8);
        }

        @Test
        void integralOfOneOverXFromOneToEIsOne() {
            final Function antiderivative = ratio(polynomial(1), polynomial(1, 0)).integral();
            assertEquals(1.0, antiderivative.evaluate(Math.E) - antiderivative.evaluate(1.0), ALLOWED_ERROR);
        }

        @Test
        void logOnlyResultIsACompositeNamedAfterTheFunction() {
            final Function antiderivative = ratio(polynomial(1), polynomial(1, 0)).integral();
            assertInstanceOf(CompositeFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void polynomialAndLogResultIsASumNamedAfterTheFunction() {
            final Function antiderivative = ratio(polynomial(1, 1), polynomial(1, -1)).integral();
            assertInstanceOf(ComplexFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final RationalFunction f = ratio(polynomial(1, 0, 0), polynomial(1, 1));
            final String before = f.printFunc();
            f.integral();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> x * x / (x + 1));
        }
    }

    // ---------- constant denominators ----------

    @Nested
    class ConstantDenominators {

        @Test
        void polynomialOverAConstantPolynomial() {
            // (x² + 1)/2: ∫ = x³/6 + x/2
            final Function antiderivative = ratio(polynomial(1, 0, 1), polynomial(2)).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
            assertValues(antiderivative, x -> x * x * x / 6 + x / 2);
        }

        @Test
        void constantOverAConstantFunction() {
            // 4 / -2 = -2, so ∫ = -2x
            final Function antiderivative = ratio(new ConstantFunction("c", 4.0, false), new ConstantFunction("d", -2.0, false)).integral();
            assertValues(antiderivative, x -> -2 * x);
        }

        @Test
        void zeroNumeratorGivesZero() {
            assertValues(ratio(polynomial(0), polynomial(1, 3)).integral(), x -> 0);
            assertValues(ratio(polynomial(0), polynomial(5)).integral(), x -> 0);
        }

        @Test
        void zeroDenominatorThrows() {
            assertThrows(ArithmeticException.class, () -> ratio(polynomial(1, 0), polynomial(0)).integral());
            assertThrows(ArithmeticException.class,
                    () -> ratio(polynomial(1, 0), new ConstantFunction("d", 0.0, false)).integral());
        }
    }

    // ---------- unsupported ----------

    @Nested
    class Unsupported {

        private final TrigonometricFunction sine = TrigonometricFunction.builder()
                .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(polynomial(1, 0)).build();

        @Test
        void denominatorWithNoRealRootsThrows() {
            // x² + 1 has no real roots (partial fractions are in RationalPartialFractionsTests)
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> ratio(polynomial(1), polynomial(1, 0, 1)).integral());
            assertTrue(e.getMessage().contains("no real roots"), e.getMessage());
        }

        @Test
        void nonPolynomialDenominatorThrows() {
            assertThrows(UnsupportedOperationException.class, () -> ratio(polynomial(1), sine).integral());
        }

        @Test
        void nonPolynomialNumeratorThrows() {
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> ratio(sine, polynomial(1, 0)).integral());
            assertTrue(e.getMessage().contains("polynomial numerator"), e.getMessage());
        }

        @Test
        void definiteIntegralOfAnUnsupportedRatioStillUsesTheNumericFallback() {
            // ∫_0^1 1/(x² + 1) dx = π/4
            assertEquals(Math.PI / 4, ratio(polynomial(1), polynomial(1, 0, 1)).integral(0.0, 1.0), 1e-8);
        }
    }
}
