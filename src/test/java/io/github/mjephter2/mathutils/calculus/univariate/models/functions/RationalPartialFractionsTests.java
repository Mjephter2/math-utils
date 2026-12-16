package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link RationalFunction#integral()} by partial fractions: a polynomial numerator over
 * a denominator of degree 2 or more that splits into real linear factors, repeated or not.
 */
public class RationalPartialFractionsTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Points away from every denominator root used below (0, ±1, ±2, 3, -3, 0.5, -0.5). */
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

    private static RationalFunction ratio(final Function numerator, final Function denominator) {
        return RationalFunction.builder()
                .funcName("f")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    /** Checks the antiderivative's values, with the constant of integration left out. */
    private static void assertValues(final Function antiderivative, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), antiderivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    /** Checks that the antiderivative's derivative, taken numerically, is the original function. */
    private static void assertDerivativeIsOriginal(final Function original) {
        final Function antiderivative = original.integral();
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
    class DistinctRoots {

        @Test
        void differenceOfSquares() {
            // ∫1 / (x² - 1) = ∫1 / ((x - 1)(x + 1)) = ½·ln|x - 1| - ½·ln|x + 1|
            assertValues(ratio(polynomial(1), polynomial(1, 0, -1)).integral(),
                    x -> 0.5 * ln(x - 1) - 0.5 * ln(x + 1));
        }

        @Test
        void linearNumerator() {
            // ∫(3x + 1) / (x² - x - 2), where x² - x - 2 = (x - 2)(x + 1):
            // = (7/3)·ln|x - 2| + (2/3)·ln|x + 1|
            assertValues(ratio(polynomial(3, 1), polynomial(1, -1, -2)).integral(),
                    x -> 7.0 / 3 * ln(x - 2) + 2.0 / 3 * ln(x + 1));
        }

        @Test
        void numeratorIsTheDerivativeOfTheDenominator() {
            // ∫2x / (x² - 1) = ln|x² - 1| = ln|x - 1| + ln|x + 1|
            assertValues(ratio(polynomial(2, 0), polynomial(1, 0, -1)).integral(), x -> ln(x * x - 1));
        }

        @Test
        void rootAtZero() {
            // ∫1 / (x² + x) = ∫1 / (x(x + 1)) = ln|x| - ln|x + 1|
            assertValues(ratio(polynomial(1), polynomial(1, 1, 0)).integral(), x -> ln(x) - ln(x + 1));
        }

        @Test
        void leadingCoefficientNotOne() {
            // ∫1 / (2x² - 2) = ½·∫1 / (x² - 1) = ¼·ln|x - 1| - ¼·ln|x + 1|
            assertValues(ratio(polynomial(1), polynomial(2, 0, -2)).integral(),
                    x -> 0.25 * ln(x - 1) - 0.25 * ln(x + 1));
        }

        @Test
        void irrationalRoots() {
            // ∫1 / (x² - 2) = (1 / (2√2))·ln|x - √2| - (1 / (2√2))·ln|x + √2|
            final double r = Math.sqrt(2);
            assertValues(ratio(polynomial(1), polynomial(1, 0, -2)).integral(),
                    x -> (ln(x - r) - ln(x + r)) / (2 * r));
        }

        @Test
        void cubicWithThreeRoots() {
            // ∫1 / (x³ - x) = ∫1 / (x(x - 1)(x + 1)), x³ - x expanded:
            // = -ln|x| + ½·ln|x - 1| + ½·ln|x + 1|
            assertValues(ratio(polynomial(1), polynomial(1, 0, -1, 0)).integral(),
                    x -> -ln(x) + 0.5 * ln(x - 1) + 0.5 * ln(x + 1));
        }

        @Test
        void quarticWithFourRoots() {
            // (x² - 1)(x² - 4) = x⁴ - 5x² + 4, roots ±1, ±2
            assertDerivativeIsOriginal(ratio(polynomial(1, 0, 3), polynomial(1, 0, -5, 0, 4)));
        }

        @Test
        void halfIntegerRoots() {
            // 4x² - 1 = (2x - 1)(2x + 1): ∫1 / (4x² - 1) = ¼·ln|2x - 1| - ¼·ln|2x + 1|
            assertValues(ratio(polynomial(1), polynomial(4, 0, -1)).integral(),
                    x -> 0.25 * ln(2 * x - 1) - 0.25 * ln(2 * x + 1));
        }
    }

    @Nested
    class RepeatedRoots {

        @Test
        void perfectSquare() {
            // ∫1 / (x² - 2x + 1) = ∫1 / (x - 1)² = -1 / (x - 1)
            assertValues(ratio(polynomial(1), polynomial(1, -2, 1)).integral(), x -> -1 / (x - 1));
        }

        @Test
        void perfectSquareWithLinearNumerator() {
            // ∫x / (x - 1)², with (x - 1)² = x² - 2x + 1: x / (x - 1)² = 1/(x - 1) + 1/(x - 1)²
            // = ln|x - 1| - 1 / (x - 1)
            assertValues(ratio(polynomial(1, 0), polynomial(1, -2, 1)).integral(), x -> ln(x - 1) - 1 / (x - 1));
        }

        @Test
        void squareOfX() {
            // ∫(x + 1) / x² = ln|x| - 1/x
            assertValues(ratio(polynomial(1, 1), polynomial(1, 0, 0)).integral(), x -> ln(x) - 1 / x);
        }

        @Test
        void cube() {
            // ∫1 / (x + 2)³, with (x + 2)³ = x³ + 6x² + 12x + 8: = -1 / (2(x + 2)²)
            assertValues(ratio(polynomial(1), polynomial(1, 6, 12, 8)).integral(),
                    x -> -1 / (2 * (x + 2) * (x + 2)));
        }

        @Test
        void repeatedAndSimpleRoots() {
            // (x - 1)²(x + 2) = x³ - 3x + 2:
            // 1 / ((x - 1)²(x + 2)) = -(1/9)/(x - 1) + (1/3)/(x - 1)² + (1/9)/(x + 2)
            // ∫ = -(1/9)·ln|x - 1| - (1/3)/(x - 1) + (1/9)·ln|x + 2|
            assertValues(ratio(polynomial(1), polynomial(1, 0, -3, 2)).integral(),
                    x -> -ln(x - 1) / 9 - 1 / (3 * (x - 1)) + ln(x + 2) / 9);
        }

        @Test
        void twoRepeatedRoots() {
            // (x - 1)²(x + 1)² = x⁴ - 2x² + 1
            assertDerivativeIsOriginal(ratio(polynomial(1, 0, 0), polynomial(1, 0, -2, 0, 1)));
        }
    }

    @Nested
    class PolynomialPart {

        @Test
        void numeratorOfHigherDegree() {
            // x³ / (x² - 1) = x + x / (x² - 1): ∫ = x²/2 + ½·ln|x - 1| + ½·ln|x + 1|
            assertValues(ratio(polynomial(1, 0, 0, 0), polynomial(1, 0, -1)).integral(),
                    x -> x * x / 2 + 0.5 * ln(x - 1) + 0.5 * ln(x + 1));
        }

        @Test
        void numeratorOfSameDegree() {
            // (x² + 1) / (x² - 1) = 1 + 2 / (x² - 1): ∫ = x + ln|x - 1| - ln|x + 1|
            assertValues(ratio(polynomial(1, 0, 1), polynomial(1, 0, -1)).integral(),
                    x -> x + ln(x - 1) - ln(x + 1));
        }

        @Test
        void exactDivisionLeavesOnlyThePolynomial() {
            // (x³ - 3x² + 2x) / (x² - 3x + 2) = x(x - 1)(x - 2) / ((x - 1)(x - 2)) = x: ∫ = x²/2
            assertValues(ratio(polynomial(1, -3, 2, 0), polynomial(1, -3, 2)).integral(), x -> x * x / 2);
        }

        @Test
        void zeroNumerator() {
            assertValues(ratio(polynomial(0), polynomial(1, 0, -1)).integral(), x -> 0);
        }

        @Test
        void constantFunctionNumerator() {
            // ∫3 / (x² - 1) with a ConstantFunction numerator
            assertValues(ratio(ConstantFunction.builder().funcName("c").value(3).build(), polynomial(1, 0, -1)).integral(),
                    x -> 1.5 * ln(x - 1) - 1.5 * ln(x + 1));
        }
    }

    @Nested
    class Results {

        @Test
        void derivativeOfTheResultIsTheOriginal() {
            assertDerivativeIsOriginal(ratio(polynomial(2, -1, 5), polynomial(1, 0, -3, 2)));
            assertDerivativeIsOriginal(ratio(polynomial(1, 0, 0, 0, 1), polynomial(1, -2, 1)));
        }

        @Test
        void definiteIntegralStillWorks() {
            // ∫ from 2 to 3 of 1 / (x² - 1) = ½·ln(2/4) - ½·ln(1/3) = ½·ln(3/2)
            assertEquals(0.5 * Math.log(1.5), ratio(polynomial(1), polynomial(1, 0, -1)).integral(2.0, 3.0), 1e-8);
        }
    }

    @Nested
    class Unsupported {

        @Test
        void irreducibleQuadraticThrows() {
            // x² + 1 has no real roots
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> ratio(polynomial(1), polynomial(1, 0, 1)).integral());
            assertTrue(e.getMessage().contains("no real roots"), e.getMessage());
        }

        @Test
        void irreducibleFactorWithARealRootThrows() {
            // x³ + x = x(x² + 1): the x² + 1 factor has no real roots
            assertThrows(UnsupportedOperationException.class,
                    () -> ratio(polynomial(1), polynomial(1, 0, 1, 0)).integral());
        }

        @Test
        void nonPolynomialDenominatorThrows() {
            final TrigonometricFunction sine = TrigonometricFunction.builder()
                    .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)).build();
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> ratio(polynomial(1), sine).integral());
            assertTrue(e.getMessage().contains("polynomial denominator"), e.getMessage());
        }
    }
}
