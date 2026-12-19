package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link TrigonometricFunction#derivative()} for all six trigonometric functions,
 * including the chain rule for non-trivial inner functions.
 */
public class TrigonometricDerivativeTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /**
     * Sample points chosen to avoid every asymptote of tan, sec, csc and cot
     * (multiples of π/2) for the inner functions used below.
     */
    private static final double[] POINTS = {-2.3, -1.1, -0.4, 0.3, 0.7, 1.2, 2.0, 2.9};

    // ---------- builders ----------

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "u", "x");
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("f")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static double sec(final double v) {
        return 1 / Math.cos(v);
    }

    private static double csc(final double v) {
        return 1 / Math.sin(v);
    }

    private static double cot(final double v) {
        return 1 / Math.tan(v);
    }

    /** Derivative of the outer function, as a formula in its argument. */
    private static DoubleUnaryOperator outerDerivative(final TrigonometricFunctionType type) {
        switch (type) {
            case SINE:
                return Math::cos;
            case COSINE:
                return v -> -Math.sin(v);
            case TANGENT:
                return v -> sec(v) * sec(v);
            case SECANT:
                return v -> sec(v) * Math.tan(v);
            case COSECANT:
                return v -> -csc(v) * cot(v);
            case COTANGENT:
                return v -> -csc(v) * csc(v);
            default:
                throw new IllegalArgumentException(type.toString());
        }
    }

    /** Central-difference estimate of f'(x), independent of the code under test. */
    private static double numericDerivative(final UnivariateFunction f, final double x) {
        final double h = 1e-5;
        return (f.evaluate(x + h) - f.evaluate(x - h)) / (2 * h);
    }

    // ---------- inner function x ----------

    @Nested
    class InnerX {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void matchesTextbookFormula(final TrigonometricFunctionType type) {
            final UnivariateFunction derivative = trig(type, polynomial(1, 0)).derivative();
            for (final double x : POINTS) {
                assertEquals(outerDerivative(type).applyAsDouble(x), derivative.evaluate(x), ALLOWED_ERROR,
                        type + "' at x = " + x);
            }
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void matchesNumericDerivative(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, polynomial(1, 0));
            final UnivariateFunction derivative = f.derivative();
            for (final double x : POINTS) {
                assertEquals(numericDerivative(f, x), derivative.evaluate(x), 1e-5, type + "' at x = " + x);
            }
        }
    }

    // ---------- chain rule ----------

    @Nested
    class ChainRule {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void scaledArgument(final TrigonometricFunctionType type) {
            // d/dx f(3x) = 3 · f'(3x); points kept away from asymptotes of 3x
            final UnivariateFunction derivative = trig(type, polynomial(3, 0)).derivative();
            for (final double x : new double[] {-0.9, -0.2, 0.2, 0.4, 0.8}) {
                assertEquals(3 * outerDerivative(type).applyAsDouble(3 * x), derivative.evaluate(x), ALLOWED_ERROR,
                        type + "'(3x) at x = " + x);
            }
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void shiftedArgument(final TrigonometricFunctionType type) {
            // d/dx f(x + 0.5) = f'(x + 0.5)
            final UnivariateFunction derivative = trig(type, polynomial(1, 0.5)).derivative();
            for (final double x : new double[] {-1.3, -0.2, 0.3, 0.6, 2.2}) {
                assertEquals(outerDerivative(type).applyAsDouble(x + 0.5), derivative.evaluate(x), ALLOWED_ERROR,
                        type + "'(x + 0.5) at x = " + x);
            }
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void quadraticArgument(final TrigonometricFunctionType type) {
            // d/dx f(x² + 1) = 2x · f'(x² + 1)
            final UnivariateFunction derivative = trig(type, polynomial(1, 0, 1)).derivative();
            for (final double x : new double[] {-0.6, -0.3, 0.2, 0.45}) {
                final double u = x * x + 1;
                assertEquals(2 * x * outerDerivative(type).applyAsDouble(u), derivative.evaluate(x), ALLOWED_ERROR,
                        type + "'(x² + 1) at x = " + x);
            }
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void constantInnerFunctionGivesZero(final TrigonometricFunctionType type) {
            // f(2) is a constant, so its derivative is 0 everywhere
            final UnivariateFunction derivative = trig(type, polynomial(2)).derivative();
            for (final double x : POINTS) {
                assertEquals(0.0, derivative.evaluate(x), ALLOWED_ERROR, type + "'(2) at x = " + x);
            }
        }

        @Test
        void nestedTrigonometricFunctions() {
            // d/dx tan(sin(x)) = cos(x) · sec²(sin(x))
            final UnivariateFunction derivative = trig(TANGENT, trig(SINE, polynomial(1, 0))).derivative();
            for (final double x : POINTS) {
                final double expected = Math.cos(x) * sec(Math.sin(x)) * sec(Math.sin(x));
                assertEquals(expected, derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
            }
        }
    }

    // ---------- known values ----------

    @Nested
    class KnownValues {

        @Test
        void tangentAtZeroIsOne() {
            assertEquals(1.0, trig(TANGENT, polynomial(1, 0)).derivative().evaluate(0.0), ALLOWED_ERROR);
        }

        @Test
        void tangentAtQuarterPiIsTwo() {
            assertEquals(2.0, trig(TANGENT, polynomial(1, 0)).derivative().evaluate(Math.PI / 4), ALLOWED_ERROR);
        }

        @Test
        void secantAtZeroIsZero() {
            assertEquals(0.0, trig(SECANT, polynomial(1, 0)).derivative().evaluate(0.0), ALLOWED_ERROR);
        }

        @Test
        void cosecantAtHalfPiIsZero() {
            assertEquals(0.0, trig(COSECANT, polynomial(1, 0)).derivative().evaluate(Math.PI / 2), ALLOWED_ERROR);
        }

        @Test
        void cotangentAtHalfPiIsMinusOne() {
            assertEquals(-1.0, trig(COTANGENT, polynomial(1, 0)).derivative().evaluate(Math.PI / 2), ALLOWED_ERROR);
        }

        @Test
        void cotangentAtQuarterPiIsMinusTwo() {
            assertEquals(-2.0, trig(COTANGENT, polynomial(1, 0)).derivative().evaluate(Math.PI / 4), ALLOWED_ERROR);
        }

        @Test
        void tangentDerivativeIsAlwaysPositive() {
            final UnivariateFunction derivative = trig(TANGENT, polynomial(1, 0)).derivative();
            for (final double x : POINTS) {
                assertTrue(derivative.evaluate(x) > 0, "tan' should be positive at x = " + x);
            }
        }

        @Test
        void cotangentDerivativeIsAlwaysNegative() {
            final UnivariateFunction derivative = trig(COTANGENT, polynomial(1, 0)).derivative();
            for (final double x : POINTS) {
                assertTrue(derivative.evaluate(x) < 0, "cot' should be negative at x = " + x);
            }
        }
    }

    // ---------- shape of the result ----------

    @Nested
    class ResultShape {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void isACompositeNamedAfterTheFunction(final TrigonometricFunctionType type) {
            final UnivariateFunction derivative = trig(type, polynomial(1, 0)).derivative();
            assertInstanceOf(CompositeFunction.class, derivative);
            assertEquals("f'", derivative.getFuncName());
        }

        @Test
        void tangentDerivativePrintsSecantSquared() {
            final String printed = trig(TANGENT, polynomial(1, 0)).derivative().printFunc();
            assertTrue(printed.startsWith("f'(x) = "), printed);
            assertEquals(2, printed.split("sec\\(x\\)", -1).length - 1, printed);
        }

        @Test
        void secantDerivativePrintsSecantAndTangent() {
            final String printed = trig(SECANT, polynomial(1, 0)).derivative().printFunc();
            assertTrue(printed.contains("sec(x)"), printed);
            assertTrue(printed.contains("tan(x)"), printed);
        }

        @Test
        void cosecantDerivativePrintsCosecantAndCotangent() {
            final String printed = trig(COSECANT, polynomial(1, 0)).derivative().printFunc();
            assertTrue(printed.contains("csc(x)"), printed);
            assertTrue(printed.contains("cot(x)"), printed);
        }

        @Test
        void cotangentDerivativePrintsCosecantSquared() {
            final String printed = trig(COTANGENT, polynomial(1, 0)).derivative().printFunc();
            assertEquals(2, printed.split("csc\\(x\\)", -1).length - 1, printed);
        }

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void originalFunctionIsUnchanged(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, polynomial(1, 0));
            final double before = f.evaluate(0.7);
            final String printedBefore = f.printFunc();
            f.derivative();
            assertEquals(before, f.evaluate(0.7), 0.0);
            assertEquals(printedBefore, f.printFunc());
        }

        @Test
        void sineAndCosineOutputIsUnchanged() {
            // These two were already supported; their printed form stays the same.
            assertEquals("f'(x) = ( 1 )( 1 )( cos(x) )", trig(SINE, polynomial(1, 0)).derivative().printFunc());
            assertEquals("f'(x) = ( 1 )( - 1 )( 1 )( sin(x) )", trig(COSINE, polynomial(1, 0)).derivative().printFunc());
        }
    }
}
