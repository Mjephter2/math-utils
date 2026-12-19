package io.github.mjephter2.mathutils.calculus;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests that functions of one variable and of several variables can be used through the shared
 * MultivariateFunction type.
 */
class MultivariateFunctionTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double DELTA = 1e-9;

    /** x² + 1 as a function of one variable. */
    private static UnivariateFunction xSquaredPlusOne() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 2), new PolynomialTerm(1, "x", 0))), "f", "x");
    }

    private static UnivariateFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    /** 2x·y + y as a function of two variables. */
    private static MultivariateFunction twoXYPlusY() {
        return new MultivariatePolynomial(
                "g", List.of(X, Y), false, List.of(
                new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 2.0),
                new MultivariatePolynomialTerm(Map.of(Y, 1.0), 1.0)));
    }

    @Nested
    class FunctionOfOneVariable {

        @Test
        void hasItsOwnVariable() {
            assertEquals(Set.of(X), xSquaredPlusOne().getVariables());
        }

        @Test
        void constantHasNoVariables() {
            assertEquals(Set.of(), constant(4).getVariables());
        }

        @Test
        void evaluatesAtTheValueOfItsVariable() {
            assertEquals(10.0, xSquaredPlusOne().evaluate(Map.of(X, 3.0)), DELTA);
        }

        @Test
        void ignoresValuesOfOtherVariables() {
            assertEquals(5.0, xSquaredPlusOne().evaluate(Map.of(X, 2.0, Y, 100.0)), DELTA);
        }

        @Test
        void missingValueForItsVariableThrows() {
            final UnivariateFunction f = xSquaredPlusOne();
            final Map<Variable, Double> onlyY = Map.of(Y, 1.0);
            final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> f.evaluate(onlyY));
            assertEquals("Missing a value for x", e.getMessage());
        }

        @Test
        void constantNeedsNoValues() {
            assertEquals(4.0, constant(4).evaluate(Map.of()), DELTA);
            assertEquals(4.0, constant(4).evaluate(Map.of(X, 9.0)), DELTA);
        }

        @Test
        void partialDerivativeInItsVariableIsTheDerivative() {
            final UnivariateFunction derivative = xSquaredPlusOne().partialDerivative(X);
            assertEquals(6.0, derivative.evaluate(3.0), DELTA);
        }

        @Test
        void partialDerivativeInAnotherVariableIsZero() {
            final UnivariateFunction derivative = xSquaredPlusOne().partialDerivative(Y);
            assertEquals(0.0, derivative.evaluate(Map.of(X, 3.0, Y, 1.0)), DELTA);
            assertEquals(Set.of(), derivative.getVariables());
        }
    }

    @Nested
    class SharedType {

        @Test
        void bothKindsAreMultivariateFunctions() {
            final List<MultivariateFunction> functions = List.of(xSquaredPlusOne(), constant(4), twoXYPlusY());
            final Map<Variable, Double> at = Map.of(X, 2.0, Y, 3.0);

            assertEquals(5.0, functions.get(0).evaluate(at), DELTA);
            assertEquals(4.0, functions.get(1).evaluate(at), DELTA);
            assertEquals(15.0, functions.get(2).evaluate(at), DELTA);
        }

        @Test
        void namesAndVariables() {
            assertEquals("f", xSquaredPlusOne().getFuncName());
            assertEquals("g", twoXYPlusY().getFuncName());
            assertEquals(Set.of(X, Y), twoXYPlusY().getVariables());
        }

        @Test
        void partialDerivativesThroughTheSharedType() {
            final MultivariateFunction g = twoXYPlusY();
            final Map<Variable, Double> at = Map.of(X, 2.0, Y, 3.0);
            // ∂/∂x (2xy + y) = 2y, ∂/∂y = 2x + 1
            assertEquals(6.0, g.partialDerivative(X).evaluate(at), DELTA);
            assertEquals(5.0, g.partialDerivative(Y).evaluate(at), DELTA);
        }

        @Test
        void rangesThroughTheSharedType() {
            final MultivariateFunction f = xSquaredPlusOne();
            assertEquals(RealSet.of(Range.atLeast(1)), f.getRange());
            assertEquals(RealSet.ofValues(4), ((MultivariateFunction) constant(4)).getRange());
        }

        @Test
        void simplifyThroughTheSharedType() {
            final MultivariateFunction f = xSquaredPlusOne();
            assertInstanceOf(UnivariateFunction.class, f.simplify());
            assertEquals(10.0, f.simplify().evaluate(Map.of(X, 3.0)), DELTA);
        }
    }
}
