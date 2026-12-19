package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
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
 * Tests for {@link AbsoluteValueFunction#derivative()}: d/dx |g(x)| = g'(x) · g(x) / |g(x)|.
 */
public class AbsoluteValueDerivativeTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Sample points that avoid the zeros of every inner function used below. */
    private static final double[] POINTS = {-3.7, -2.5, -1.3, -0.6, 0.4, 0.9, 1.7, 2.8, 4.1};

    // ---------- builders ----------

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

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("g")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    /** Checks the derivative against the given formula at every sample point where g is not zero. */
    private static void assertDerivative(final UnivariateFunction f, final DoubleUnaryOperator expected) {
        final UnivariateFunction derivative = f.derivative();
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    /** Central difference of f at x, as an independent check of the derivative. */
    private static double centralDifference(final UnivariateFunction f, final double x) {
        final double h = 1e-6;
        return (f.evaluate(x + h) - f.evaluate(x - h)) / (2 * h);
    }

    // ---------- polynomial inner functions ----------

    @Nested
    class PolynomialInner {

        @Test
        void absOfXIsTheSignOfX() {
            assertDerivative(abs(polynomial(1, 0)), Math::signum);
        }

        @Test
        void absOfMinusXIsTheSignOfX() {
            // |-x| = |x|, so the derivative is still sign(x)
            assertDerivative(abs(polynomial(-1, 0)), Math::signum);
        }

        @Test
        void absOfLinearFunction() {
            // |2x + 3|' = 2 · sign(2x + 3)
            assertDerivative(abs(polynomial(2, 3)), x -> 2 * Math.signum(2 * x + 3));
        }

        @Test
        void absOfDecreasingLinearFunction() {
            // |-3x + 1|' = -3 · sign(-3x + 1)
            assertDerivative(abs(polynomial(-3, 1)), x -> -3 * Math.signum(-3 * x + 1));
        }

        @Test
        void absOfQuadraticWithTwoRoots() {
            // |x² - 4|' = 2x · sign(x² - 4); the sign flips at ±2
            assertDerivative(abs(polynomial(1, 0, -4)), x -> 2 * x * Math.signum(x * x - 4));
        }

        @Test
        void absOfQuadraticThatIsAlwaysPositive() {
            // |x² + 1| = x² + 1, so the derivative is 2x
            assertDerivative(abs(polynomial(1, 0, 1)), x -> 2 * x);
        }

        @Test
        void absOfQuadraticThatIsAlwaysNegative() {
            // |-x² - 1| = x² + 1, so the derivative is 2x
            assertDerivative(abs(polynomial(-1, 0, -1)), x -> 2 * x);
        }

        @Test
        void absOfCubic() {
            // |x³|' = 3x² · sign(x) = 3x|x|
            assertDerivative(abs(polynomial(1, 0, 0, 0)), x -> 3 * x * Math.abs(x));
        }

        @Test
        void absOfCubicWithThreeRoots() {
            // |x³ - x|' = (3x² - 1) · sign(x³ - x)
            assertDerivative(abs(polynomial(1, 0, -1, 0)),
                    x -> (3 * x * x - 1) * Math.signum(x * x * x - x));
        }

        @ParameterizedTest
        @ValueSource(doubles = {-3.7, -2.5, -1.3, -0.6, 0.4, 0.9, 1.7, 2.8, 4.1})
        void matchesCentralDifference(final double x) {
            final UnivariateFunction f = abs(polynomial(1, -1, -6)); // |x² - x - 6|, roots at -2 and 3
            assertEquals(centralDifference(f, x), f.derivative().evaluate(x), 1e-5);
        }
    }

    // ---------- other inner functions ----------

    @Nested
    class OtherInner {

        @Test
        void absOfSine() {
            // |sin x|' = cos x · sign(sin x)
            assertDerivative(abs(trig(TrigonometricFunctionType.SINE, polynomial(1, 0))),
                    x -> Math.cos(x) * Math.signum(Math.sin(x)));
        }

        @Test
        void absOfCosineOfAPolynomial() {
            // |cos(2x)|' = -2 sin(2x) · sign(cos(2x))
            assertDerivative(abs(trig(TrigonometricFunctionType.COSINE, polynomial(2, 0))),
                    x -> -2 * Math.sin(2 * x) * Math.signum(Math.cos(2 * x)));
        }

        @Test
        void absOfExponentialIsTheExponentialItself() {
            // e^x > 0, so |e^x|' = e^x
            final ExponentialFunction exp = ExponentialFunction.builder()
                    .funcName("g")
                    .varName("x")
                    .base(Math.E)
                    .exponent(polynomial(1, 0))
                    .build();
            assertDerivative(abs(exp), Math::exp);
        }

        @Test
        void absOfAbsIsTheSameAsAbs() {
            // ||x - 1||' = |x - 1|' = sign(x - 1)
            final AbsoluteValueFunction inner = AbsoluteValueFunction.builder()
                    .funcName("h")
                    .varName("x")
                    .innerFunction(polynomial(1, -1))
                    .build();
            assertDerivative(abs(inner), x -> Math.signum(x - 1));
        }
    }

    // ---------- constant inner functions ----------

    @Nested
    class ConstantInner {

        @ParameterizedTest
        @ValueSource(doubles = {-7.5, -1, 0, 1, 42})
        void derivativeOfAbsOfAConstantIsZeroEverywhere(final double value) {
            final UnivariateFunction derivative = abs(constant(value)).derivative();
            for (final double x : POINTS) {
                assertEquals(0.0, derivative.evaluate(x), 0.0, "at x = " + x);
            }
            assertEquals(0.0, derivative.evaluate(0.0), 0.0);
        }

        @Test
        void derivativeOfAbsOfAConstantIsAConstantPolynomial() {
            final UnivariateFunction derivative = abs(constant(3)).derivative();
            assertInstanceOf(PolynomialFunction.class, derivative);
            assertEquals("f'", derivative.getFuncName());
            assertEquals("x", derivative.getVarName());
        }
    }

    // ---------- where the inner function is zero ----------

    @Nested
    class AtZerosOfTheInnerFunction {

        @Test
        void absOfXHasNoDerivativeAtZero() {
            assertTrue(Double.isNaN(abs(polynomial(1, 0)).derivative().evaluate(0.0)));
        }

        @ParameterizedTest
        @ValueSource(doubles = {-2, 2})
        void absOfXSquaredMinusFourHasNoDerivativeAtItsRoots(final double root) {
            assertTrue(Double.isNaN(abs(polynomial(1, 0, -4)).derivative().evaluate(root)));
        }

        @Test
        void oneSidedValuesNextToTheCornerDiffer() {
            // |x| has slope -1 just left of 0 and +1 just right of it
            final UnivariateFunction derivative = abs(polynomial(1, 0)).derivative();
            assertEquals(-1.0, derivative.evaluate(-1e-9), 0.0);
            assertEquals(1.0, derivative.evaluate(1e-9), 0.0);
        }

        @Test
        void limitOfTheDerivativeAtTheCornerDoesNotExist() {
            final UnivariateFunction derivative = abs(polynomial(1, 0)).derivative();
            assertThrows(ArithmeticException.class, () -> derivative.limit(0.0));
        }
    }

    // ---------- structure ----------

    @Nested
    class Structure {

        @Test
        void derivativeIsACompositeNamedAfterTheFunction() {
            final UnivariateFunction derivative = abs(polynomial(2, 3)).derivative();
            assertInstanceOf(CompositeFunction.class, derivative);
            assertEquals("f'", derivative.getFuncName());
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void derivativeDoesNotChangeTheOriginalFunction() {
            final AbsoluteValueFunction f = abs(polynomial(1, 0, -4));
            final String before = f.printFunc();
            f.derivative();
            assertEquals(before, f.printFunc());
            for (final double x : POINTS) {
                assertEquals(Math.abs(x * x - 4), f.evaluate(x), ALLOWED_ERROR);
            }
        }

        @Test
        void derivativeIsIndependentOfLaterUse() {
            final AbsoluteValueFunction f = abs(polynomial(1, 0));
            final UnivariateFunction first = f.derivative();
            final UnivariateFunction second = f.derivative();
            for (final double x : POINTS) {
                assertEquals(first.evaluate(x), second.evaluate(x), 0.0);
            }
        }
    }
}
