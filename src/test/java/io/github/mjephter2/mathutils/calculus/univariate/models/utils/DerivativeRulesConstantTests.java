package io.github.mjephter2.mathutils.calculus.univariate.models.utils;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.utils.DerivativeUtils;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link DerivativeUtils#productRule} and {@link DerivativeUtils#quotientRule} when one or
 * both functions are a {@link ConstantFunction}, which has no variable (getVarName() is null).
 */
public class DerivativeRulesConstantTests {

    private static final double ALLOWED_ERROR = 1e-9;

    /** Sample points away from the zeros of the denominators used below. */
    private static final double[] POINTS = {-2.5, -1.5, -0.5, 0.5, 1.5, 2.5};

    /** Polynomial from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final String varName, final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], varName, degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", varName);
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static void assertValues(final Function derivative, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    @Nested
    class ProductRule {

        @Test
        void constantFirst() {
            // (3 · x²)' = 6x
            final Function derivative = DerivativeUtils.productRule(constant(3), polynomial("x", 1, 0, 0));
            assertValues(derivative, x -> 6 * x);
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void constantSecond() {
            // ((x³ - x) · -2)' = -2(3x² - 1) = -6x² + 2
            final Function derivative = DerivativeUtils.productRule(polynomial("x", 1, 0, -1, 0), constant(-2));
            assertValues(derivative, x -> -6 * x * x + 2);
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void constantKeepsTheOtherVariable() {
            assertEquals("y", DerivativeUtils.productRule(constant(5), polynomial("y", 1, 0)).getVarName());
            assertEquals("y", DerivativeUtils.productRule(polynomial("y", 1, 0), constant(5)).getVarName());
        }

        @Test
        void zeroConstant() {
            // (0 · x²)' = 0
            assertValues(DerivativeUtils.productRule(constant(0), polynomial("x", 1, 0, 0)), x -> 0);
        }

        @Test
        void twoConstants() {
            // (2 · 7)' = 0, with no variable
            final Function derivative = DerivativeUtils.productRule(constant(2), constant(7));
            assertValues(derivative, x -> 0);
            assertNull(derivative.getVarName());
        }

        @Test
        void differentVariablesStillThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> DerivativeUtils.productRule(polynomial("x", 1, 0), polynomial("y", 1, 0)));
        }
    }

    @Nested
    class QuotientRule {

        @Test
        void constantNumerator() {
            // (3 / (x² + 1))' = -6x / (x² + 1)²
            final Function derivative = DerivativeUtils.quotientRule(constant(3), polynomial("x", 1, 0, 1));
            assertValues(derivative, x -> -6 * x / Math.pow(x * x + 1, 2));
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void constantDenominator() {
            // ((x² + 3x) / 4)' = (2x + 3) / 4
            final Function derivative = DerivativeUtils.quotientRule(polynomial("x", 1, 3, 0), constant(4));
            assertValues(derivative, x -> (2 * x + 3) / 4);
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void negativeConstantNumerator() {
            // (-1 / x)' = 1 / x²
            assertValues(DerivativeUtils.quotientRule(constant(-1), polynomial("x", 1, 0)), x -> 1 / (x * x));
        }

        @Test
        void constantKeepsTheOtherVariable() {
            assertEquals("y", DerivativeUtils.quotientRule(constant(5), polynomial("y", 1, 1)).getVarName());
            assertEquals("y", DerivativeUtils.quotientRule(polynomial("y", 1, 1), constant(5)).getVarName());
        }

        @Test
        void twoConstants() {
            // (2 / 7)' = 0, with no variable
            final Function derivative = DerivativeUtils.quotientRule(constant(2), constant(7));
            assertValues(derivative, x -> 0);
            assertNull(derivative.getVarName());
        }

        @Test
        void differentVariablesStillThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> DerivativeUtils.quotientRule(polynomial("x", 1, 0), polynomial("y", 1, 1)));
        }
    }
}
