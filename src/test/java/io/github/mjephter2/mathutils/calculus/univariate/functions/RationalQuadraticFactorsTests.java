package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link RationalFunction#integral()} by partial fractions when the denominator has
 * quadratic factors with no real roots, which integrate to ln and arctan terms.
 */
public class RationalQuadraticFactorsTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Points away from every real denominator root used below (0, ±1, 2). */
    private static final double[] POINTS = {-4.5, -2.5, -1.5, -0.75, -0.25, 0.25, 0.75, 1.5, 2.5, 4.5};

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

    private static RationalFunction ratio(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder()
                .funcName("f")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    /** Checks the antiderivative's values, with the constant of integration left out. */
    private static void assertValues(final UnivariateFunction antiderivative, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), antiderivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    /** Checks that the antiderivative's derivative, taken numerically, is the original function. */
    private static void assertDerivativeIsOriginal(final UnivariateFunction original) {
        final UnivariateFunction antiderivative = original.integral();
        final double h = 1e-5;
        for (final double x : POINTS) {
            final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
            assertEquals(original.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(original.evaluate(x))), "at x = " + x);
        }
    }

    private static double ln(final double value) {
        return Math.log(Math.abs(value));
    }

    @Nested
    class SingleQuadratic {

        @Test
        void oneOverXSquaredPlusOne() {
            // ∫1 / (x² + 1) = arctan x
            assertValues(ratio(polynomial(1), polynomial(1, 0, 1)).integral(), Math::atan);
        }

        @Test
        void xOverXSquaredPlusOne() {
            // ∫x / (x² + 1) = ½·ln(x² + 1)
            assertValues(ratio(polynomial(1, 0), polynomial(1, 0, 1)).integral(), x -> 0.5 * Math.log(x * x + 1));
        }

        @Test
        void linearNumerator() {
            // ∫(2x + 3) / (x² + 1) = ln(x² + 1) + 3·arctan x
            assertValues(ratio(polynomial(2, 3), polynomial(1, 0, 1)).integral(),
                    x -> Math.log(x * x + 1) + 3 * Math.atan(x));
        }

        @Test
        void otherConstantTerm() {
            // ∫1 / (x² + 4) = ½·arctan(x/2)
            assertValues(ratio(polynomial(1), polynomial(1, 0, 4)).integral(), x -> 0.5 * Math.atan(x / 2));
        }

        @Test
        void completedSquare() {
            // x² + 2x + 5 = (x + 1)² + 4: ∫1 / (x² + 2x + 5) = ½·arctan((x + 1)/2)
            assertValues(ratio(polynomial(1), polynomial(1, 2, 5)).integral(), x -> 0.5 * Math.atan((x + 1) / 2));
        }

        @Test
        void completedSquareWithLinearNumerator() {
            // ∫x / (x² + 2x + 5) = ½·ln(x² + 2x + 5) - ½·arctan((x + 1)/2)
            assertValues(ratio(polynomial(1, 0), polynomial(1, 2, 5)).integral(),
                    x -> 0.5 * Math.log(x * x + 2 * x + 5) - 0.5 * Math.atan((x + 1) / 2));
        }

        @Test
        void leadingCoefficientNotOne() {
            // ∫1 / (2x² + 2) = ½·arctan x
            assertValues(ratio(polynomial(1), polynomial(2, 0, 2)).integral(), x -> 0.5 * Math.atan(x));
        }

        @Test
        void numeratorOfHigherDegree() {
            // x³ / (x² + 1) = x - x / (x² + 1): ∫ = x²/2 - ½·ln(x² + 1)
            assertValues(ratio(polynomial(1, 0, 0, 0), polynomial(1, 0, 1)).integral(),
                    x -> x * x / 2 - 0.5 * Math.log(x * x + 1));
        }
    }

    @Nested
    class MixedFactors {

        @Test
        void linearTimesQuadratic() {
            // x³ + x = x(x² + 1): 1 / (x(x² + 1)) = 1/x - x/(x² + 1)
            // ∫ = ln|x| - ½·ln(x² + 1)
            assertValues(ratio(polynomial(1), polynomial(1, 0, 1, 0)).integral(),
                    x -> ln(x) - 0.5 * Math.log(x * x + 1));
        }

        @Test
        void shiftedLinearTimesQuadratic() {
            // (x - 1)(x² + 1) = x³ - x² + x - 1:
            // 1 / ((x - 1)(x² + 1)) = ½/(x - 1) - ½(x + 1)/(x² + 1)
            // ∫ = ½·ln|x - 1| - ¼·ln(x² + 1) - ½·arctan x
            assertValues(ratio(polynomial(1), polynomial(1, -1, 1, -1)).integral(),
                    x -> 0.5 * ln(x - 1) - 0.25 * Math.log(x * x + 1) - 0.5 * Math.atan(x));
        }

        @Test
        void twoDifferentQuadratics() {
            // (x² + 1)(x² + 4) = x⁴ + 5x² + 4: 1/((x² + 1)(x² + 4)) = (1/3)/(x² + 1) - (1/3)/(x² + 4)
            // ∫ = (1/3)·arctan x - (1/6)·arctan(x/2)
            assertValues(ratio(polynomial(1), polynomial(1, 0, 5, 0, 4)).integral(),
                    x -> Math.atan(x) / 3 - Math.atan(x / 2) / 6);
        }

        @Test
        void xToTheFourthPlusOne() {
            // x⁴ + 1 = (x² + √2x + 1)(x² - √2x + 1), found from its complex roots
            assertDerivativeIsOriginal(ratio(polynomial(1), polynomial(1, 0, 0, 0, 1)));
        }

        @Test
        void cubeMinusOne() {
            // x³ - 1 = (x - 1)(x² + x + 1)
            assertDerivativeIsOriginal(ratio(polynomial(1, 0), polynomial(1, 0, 0, -1)));
        }

        @Test
        void repeatedLinearAndQuadratic() {
            // x²(x² + 1) = x⁴ + x²: 1/(x²(x² + 1)) = 1/x² - 1/(x² + 1), ∫ = -1/x - arctan x
            assertValues(ratio(polynomial(1), polynomial(1, 0, 1, 0, 0)).integral(), x -> -1 / x - Math.atan(x));
        }

        @Test
        void sixthDegree() {
            // (x - 2)(x² + 1)(x² + x + 3)(x + 1), multiplied out by product()
            assertDerivativeIsOriginal(ratio(polynomial(3, 0, -1, 2), product(
                    polynomial(1, -2), polynomial(1, 0, 1), polynomial(1, 1, 3), polynomial(1, 1))));
        }
    }

    @Nested
    class RepeatedQuadratics {

        @Test
        void squareOfXSquaredPlusOne() {
            // (x² + 1)² = x⁴ + 2x² + 1: ∫1 / (x² + 1)² = x / (2(x² + 1)) + ½·arctan x
            assertValues(ratio(polynomial(1), polynomial(1, 0, 2, 0, 1)).integral(),
                    x -> x / (2 * (x * x + 1)) + 0.5 * Math.atan(x));
        }

        @Test
        void xOverSquare() {
            // ∫x / (x² + 1)² = -1 / (2(x² + 1))
            assertValues(ratio(polynomial(1, 0), polynomial(1, 0, 2, 0, 1)).integral(), x -> -1 / (2 * (x * x + 1)));
        }

        @Test
        void cubeOfXSquaredPlusOne() {
            // (x² + 1)³ = x⁶ + 3x⁴ + 3x² + 1:
            // ∫1/(x² + 1)³ = x/(4(x² + 1)²) + 3x/(8(x² + 1)) + (3/8)·arctan x
            assertValues(ratio(polynomial(1), polynomial(1, 0, 3, 0, 3, 0, 1)).integral(),
                    x -> x / (4 * Math.pow(x * x + 1, 2)) + 3 * x / (8 * (x * x + 1)) + 3.0 / 8 * Math.atan(x));
        }

        @Test
        void squareOfACompletedSquare() {
            // (x² + 2x + 2)² = x⁴ + 4x³ + 8x² + 8x + 4, with a linear numerator
            assertDerivativeIsOriginal(ratio(polynomial(3, -1), polynomial(1, 4, 8, 8, 4)));
        }

        @Test
        void repeatedQuadraticTimesLinear() {
            // x(x² + 1)² = x⁵ + 2x³ + x
            assertDerivativeIsOriginal(ratio(polynomial(1, 0, 1), polynomial(1, 0, 2, 0, 1, 0)));
        }
    }

    @Nested
    class Results {

        @Test
        void definiteIntegralMatchesTheAntiderivative() {
            // ∫ from 0 to 1 of 1 / (x² + 1) = π/4
            final RationalFunction f = ratio(polynomial(1), polynomial(1, 0, 1));
            final UnivariateFunction antiderivative = f.integral();
            assertEquals(Math.PI / 4, antiderivative.evaluate(1.0) - antiderivative.evaluate(0.0), 1e-12);
            assertEquals(Math.PI / 4, f.integral(0.0, 1.0), 1e-8);
        }
    }

    @Nested
    class ExtremeSizes {

        /** ∫ from 0 to √c of 1 / (x² + c) = π / (4√c), whatever the size of c. */
        private void assertQuarterTurn(final double c) {
            final UnivariateFunction antiderivative = ratio(polynomial(1), polynomial(1, 0, c)).integral();
            final double expected = Math.PI / 4 / Math.sqrt(c);
            final double actual = antiderivative.evaluate(Math.sqrt(c)) - antiderivative.evaluate(0.0);
            assertEquals(expected, actual, 1e-12 * expected, "for c = " + c);
        }

        @Test
        void largeConstantTerms() {
            assertQuarterTurn(1e110);
            assertQuarterTurn(1e200);
            assertQuarterTurn(1e300);
        }

        @Test
        void smallConstantTerms() {
            assertQuarterTurn(1e-30);
            assertQuarterTurn(1e-200);
            assertQuarterTurn(1e-300);
        }

        @Test
        void twoLargeQuadratics() {
            // 1 / ((x² + c)(x² + 2c)) = (1/c)·(1 / (x² + c) - 1 / (x² + 2c)) with c = 10¹⁰⁰
            final double c = 1e100;
            final UnivariateFunction antiderivative = ratio(polynomial(1), product(polynomial(1, 0, c), polynomial(1, 0, 2 * c))).integral();
            final double x = Math.sqrt(c);
            final double expected = (Math.atan(x / Math.sqrt(c)) / Math.sqrt(c) - Math.atan(x / Math.sqrt(2 * c)) / Math.sqrt(2 * c)) / c;
            assertEquals(expected, antiderivative.evaluate(x) - antiderivative.evaluate(0.0), 1e-9 * expected);
        }

        @Test
        void rootsTooFarApartInSizeThrow() {
            // x⁴ + 10³⁰⁰x² + 1 has roots near ±10¹⁵⁰i and ±10⁻¹⁵⁰i; their fourth powers overflow
            assertThrows(ArithmeticException.class, () -> ratio(polynomial(1), polynomial(1, 0, 1e300, 0, 1)).integral());
        }
    }

    /** The product of polynomials, expanded. */
    private static PolynomialFunction product(final PolynomialFunction... factors) {
        PolynomialFunction result = polynomial(1);
        for (final PolynomialFunction factor : factors) {
            result = result.multiplyBy(factor);
        }
        return result;
    }
}
