package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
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
 * Tests for {@link RadicalFunction#integral()} with a linear body ax + b:
 * ∫ⁿ√g = n / ((n + 1)a) · g · ⁿ√g.
 */
public class RadicalIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-10;

    /** Points where every odd-root body below is defined, on both sides of its zero. */
    private static final double[] POINTS = {-8, -3, -1, -0.5, 0, 0.25, 1, 2, 8};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "g", "x");
    }

    private static RadicalFunction root(final double rootIndex, final UnivariateFunction body) {
        return RadicalFunction.builder()
                .funcName("f")
                .varName("x")
                .rootIndex(rootIndex)
                .body(body)
                .build();
    }

    private static void assertValues(final UnivariateFunction function, final double[] points, final DoubleUnaryOperator expected) {
        for (final double x : points) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    // ---------- closed forms ----------

    @Nested
    class ClosedForms {

        @Test
        void squareRootOfX() {
            // ∫√x = (2/3) x √x
            assertValues(root(2, polynomial(1, 0)).integral(), new double[]{0, 0.25, 1, 4, 9},
                    x -> 2.0 / 3 * x * Math.sqrt(x));
        }

        @Test
        void squareRootFunctionOfX() {
            assertValues(new SquareRootFunction("f", "x", polynomial(1, 0)).integral(), new double[]{0, 1, 4},
                    x -> 2.0 / 3 * x * Math.sqrt(x));
        }

        @Test
        void cubeRootOfXOnBothSidesOfZero() {
            // ∫∛x = (3/4) x ∛x, which is (3/4)|x|^(4/3) for negative x as well
            assertValues(root(3, polynomial(1, 0)).integral(), POINTS,
                    x -> 0.75 * Math.pow(Math.abs(x), 4.0 / 3));
        }

        @Test
        void squareRootOfALinearBodyWithAnOffset() {
            // ∫√(2x + 1) = (1/3)(2x + 1)^(3/2)
            assertValues(root(2, polynomial(2, 1)).integral(), new double[]{-0.5, 0, 1, 4},
                    x -> Math.pow(2 * x + 1, 1.5) / 3);
        }

        @Test
        void fourthRootOfADecreasingBody() {
            // ∫∜(4 - x) = -(4/5)(4 - x)^(5/4), defined for x ≤ 4
            assertValues(root(4, polynomial(-1, 4)).integral(), new double[]{-12, 0, 3, 4},
                    x -> -0.8 * Math.pow(4 - x, 1.25));
        }

        @Test
        void fifthRootThroughANegativeBody() {
            // ∫⁵√(3x - 2) = (5/18)|3x - 2|^(6/5)
            assertValues(root(5, polynomial(3, -2)).integral(), POINTS,
                    x -> 5.0 / 18 * Math.pow(Math.abs(3 * x - 2), 1.2));
        }

        @Test
        void antiderivativeIsZeroWhereTheBodyIsZero() {
            assertEquals(0.0, root(3, polynomial(2, -1)).integral().evaluate(0.5), 0.0);
            assertEquals(0.0, root(2, polynomial(2, -1)).integral().evaluate(0.5), 0.0);
        }

        @ParameterizedTest(name = "{0}√({1}x + {2})")
        @CsvSource({"3, 1, 0", "3, -2, 1", "5, 3, -2", "7, 0.5, 1", "3, 1, 5"})
        void derivativeOfTheAntiderivativeIsTheFunctionForOddRoots(final double n, final double a, final double b) {
            final RadicalFunction f = root(n, polynomial(a, b));
            final UnivariateFunction antiderivative = f.integral();
            final double h = 1e-6;
            for (final double x : POINTS) {
                final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
                assertEquals(f.evaluate(x), slope, 1e-6, "at x = " + x);
            }
        }

        @ParameterizedTest(name = "{0}√({1}x + {2}) at x = {3}")
        @CsvSource({"2, 1, 0, 1", "2, 1, 0, 9", "2, 2, 1, 3", "4, -1, 4, 0", "4, -1, 4, -10", "6, 3, 1, 2"})
        void derivativeOfTheAntiderivativeIsTheFunctionForEvenRoots(
                final double n, final double a, final double b, final double x) {
            final RadicalFunction f = root(n, polynomial(a, b));
            final UnivariateFunction antiderivative = f.integral();
            final double h = 1e-6;
            final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
            assertEquals(f.evaluate(x), slope, 1e-6);
        }

        @ParameterizedTest(name = "∫ from {3} to {4} of {0}√({1}x + {2})")
        @CsvSource({
                "2, 1, 0, 0, 4",
                "2, 2, 1, 0, 4",
                "3, 1, 0, -8, 8",
                "3, 1, 0, -8, 1",
                "5, 3, -2, -2, 3",
                "4, -1, 4, -12, 4",
        })
        void antiderivativeGivesTheDefiniteIntegral(
                final double n, final double a, final double b, final double lower, final double upper) {
            final RadicalFunction f = root(n, polynomial(a, b));
            final UnivariateFunction antiderivative = f.integral();
            final double exact = antiderivative.evaluate(upper) - antiderivative.evaluate(lower);
            assertEquals(NumericIntegration.integrate(f, lower, upper), exact, 1e-6);
        }

        @Test
        void areaUnderSquareRootOfXFromZeroToFourIsSixteenThirds() {
            final UnivariateFunction antiderivative = root(2, polynomial(1, 0)).integral();
            assertEquals(16.0 / 3, antiderivative.evaluate(4.0) - antiderivative.evaluate(0.0), ALLOWED_ERROR);
        }

        @Test
        void areaUnderCubeRootOfXFromMinusEightToEightIsZero() {
            // ∛x is odd, so the signed area over [-8, 8] cancels
            final UnivariateFunction antiderivative = root(3, polynomial(1, 0)).integral();
            assertEquals(0.0, antiderivative.evaluate(8.0) - antiderivative.evaluate(-8.0), ALLOWED_ERROR);
        }

        @Test
        void antiderivativeIsACompositeNamedAfterTheFunction() {
            final UnivariateFunction antiderivative = root(3, polynomial(1, 0)).integral();
            assertInstanceOf(CompositeFunction.class, antiderivative);
            assertEquals("∫f", antiderivative.getFuncName());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final RadicalFunction f = root(3, polynomial(2, -1));
            final String before = f.printFunc();
            f.integral();
            assertEquals(before, f.printFunc());
            assertValues(f, POINTS, x -> Math.cbrt(2 * x - 1));
        }
    }

    // ---------- constant bodies ----------

    @Nested
    class Constants {

        @ParameterizedTest(name = "{0}√({1}) integrates to {2}x")
        @CsvSource({"3, -8, -2", "3, 27, 3", "2, 9, 3", "2, 0, 0", "4, 16, 2", "5, -32, -2"})
        void constantPolynomialBodyGivesALine(final double n, final double value, final double expectedSlope) {
            final UnivariateFunction antiderivative = root(n, polynomial(value)).integral();
            assertInstanceOf(PolynomialFunction.class, antiderivative);
            assertTrue(antiderivative.isIndefiniteIntegral());
            assertEquals("∫f", antiderivative.getFuncName());
            assertValues(antiderivative, POINTS, x -> expectedSlope * x);
        }

        @Test
        void constantFunctionBody() {
            final UnivariateFunction antiderivative = root(3, new ConstantFunction("c", -27.0, false)).integral();
            assertValues(antiderivative, POINTS, x -> -3 * x);
        }

        @Test
        void evenRootOfANegativeConstantIsUndefined() {
            assertThrows(ArithmeticException.class, () -> root(2, polynomial(-4)).integral());
            assertThrows(ArithmeticException.class, () -> root(4, new ConstantFunction("c", -1.0, false)).integral());
        }
    }

    // ---------- unsupported bodies ----------

    @Nested
    class Unsupported {

        @Test
        void quadraticBodyThrows() {
            final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                    () -> root(2, polynomial(1, 0, 1)).integral());
            assertTrue(e.getMessage().contains("linear body"), e.getMessage());
        }

        @Test
        void sineBodyThrows() {
            final TrigonometricFunction sine = TrigonometricFunction.builder()
                    .funcName("s").varName("x").trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(polynomial(1, 0)).build();
            assertThrows(UnsupportedOperationException.class, () -> root(3, sine).integral());
        }

        @Test
        void definiteIntegralOfANonLinearBodyStillUsesTheNumericFallback() {
            // ∫_0^1 √(x² + 1) dx = (√2 + asinh 1) / 2
            final double expected = (Math.sqrt(2) + Math.log(1 + Math.sqrt(2))) / 2;
            assertEquals(expected, root(2, polynomial(1, 0, 1)).integral(0.0, 1.0), 1e-8);
        }
    }
}
