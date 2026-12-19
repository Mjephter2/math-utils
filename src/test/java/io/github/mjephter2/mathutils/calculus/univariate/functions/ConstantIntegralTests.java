package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ConstantFunction#integral()}, {@link ConstantFunction#integral(String)} and
 * {@link ConstantFunction#integral(double, double)}: ∫c = c·x, with the constant of integration
 * left out.
 */
public class ConstantIntegralTests {

    private static final double DELTA = 1e-12;
    private static final double[] POINTS = {-3.5, -1, 0, 0.25, 2, 10};

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    @Nested
    class NoArgument {

        @ParameterizedTest
        @ValueSource(doubles = {3, -2.5, 0.1, 1e6})
        void isValueTimesX(final double value) {
            final UnivariateFunction integral = constant(value).integral();
            for (final double x : POINTS) {
                assertEquals(value * x, integral.evaluate(x), DELTA * Math.max(1, Math.abs(value * x)), "at x = " + x);
            }
        }

        @Test
        void usesTheVariableX() {
            final UnivariateFunction integral = constant(4).integral();
            assertEquals(ConstantFunction.DEFAULT_INTEGRAL_VARIABLE, integral.getVarName());
            assertEquals("x", integral.getVarName());
        }

        @Test
        void isAnIndefiniteIntegralPolynomial() {
            final UnivariateFunction integral = constant(4).integral();
            assertInstanceOf(PolynomialFunction.class, integral);
            assertTrue(integral.isIndefiniteIntegral());
            assertEquals("∫c", integral.getFuncName());
        }

        @Test
        void zeroGivesZero() {
            final UnivariateFunction integral = constant(0).integral();
            for (final double x : POINTS) {
                assertEquals(0, integral.evaluate(x), DELTA);
            }
        }

        @Test
        void derivativeGivesTheConstantBack() {
            // (5x)' = 5
            final UnivariateFunction derivative = constant(5).integral().derivative();
            for (final double x : POINTS) {
                assertEquals(5, derivative.evaluate(x), DELTA);
            }
        }

        @Test
        void sameAsIntegralInX() {
            assertEquals(constant(-7).integral("x"), constant(-7).integral());
        }
    }

    @Nested
    class NamedVariable {

        @Test
        void usesTheGivenVariable() {
            final UnivariateFunction integral = constant(2).integral("t");
            assertEquals("t", integral.getVarName());
            assertEquals(6, integral.evaluate(3.0), DELTA);
            assertTrue(integral.isIndefiniteIntegral());
        }
    }

    @Nested
    class Definite {

        @Test
        void isValueTimesWidth() {
            // ∫ from 1 to 4 of 3 = 9
            assertEquals(9, constant(3).integral(1, 4), DELTA);
        }

        @Test
        void reversedBoundsChangeSign() {
            assertEquals(-9, constant(3).integral(4, 1), DELTA);
        }

        @Test
        void negativeConstant() {
            // ∫ from -2 to 2 of -1.5 = -6
            assertEquals(-6, constant(-1.5).integral(-2, 2), DELTA);
        }

        @Test
        void sameBoundsGiveZero() {
            assertEquals(0, constant(8).integral(5, 5), DELTA);
        }
    }
}
