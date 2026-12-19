package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for partial derivatives of multivariate polynomial terms and polynomials.
 */
public class MultivariatePolynomialPartialDerivativeTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }

    @Test
    void termWithoutTheVariableIsZero() {
        // ∂/∂x (3y) = 0 (this returned 3y)
        final MultivariatePolynomialTerm derivative = term(3, Map.of(Y, 1.0)).partialDerivative(X);

        assertEquals(0.0, derivative.getCoefficient(), DELTA);
        assertTrue(derivative.isConstant());
    }

    @Test
    void constantTermIsZero() {
        // ∂/∂x 7 = 0
        final MultivariatePolynomialTerm derivative = term(7, Map.of()).partialDerivative(X);

        assertEquals(0.0, derivative.getCoefficient(), DELTA);
        assertTrue(derivative.isConstant());
    }

    @Test
    void powerRule() {
        // ∂/∂x (2x³y) = 6x²y
        final MultivariatePolynomialTerm derivative = term(2, Map.of(X, 3.0, Y, 1.0)).partialDerivative(X);

        assertEquals(6.0, derivative.getCoefficient(), DELTA);
        assertEquals(Map.of(X, 2.0, Y, 1.0), derivative.getVariableToExponentMap());
    }

    @Test
    void exponentOneDropsTheVariable() {
        // ∂/∂x (3xy) = 3y, with no x left
        final MultivariatePolynomialTerm derivative = term(3, Map.of(X, 1.0, Y, 1.0)).partialDerivative(X);

        assertEquals(3.0, derivative.getCoefficient(), DELTA);
        assertEquals(Map.of(Y, 1.0), derivative.getVariableToExponentMap());
        assertFalse(derivative.containsVariable(X));
    }

    @Test
    void linearTermBecomesItsCoefficient() {
        // ∂/∂x (5x) = 5
        final MultivariatePolynomialTerm derivative = term(5, Map.of(X, 1.0)).partialDerivative(X);

        assertEquals(5.0, derivative.getCoefficient(), DELTA);
        assertTrue(derivative.isConstant());
    }

    @Test
    void negativeAndFractionalExponents() {
        // ∂/∂x (4x^-2) = -8x^-3, ∂/∂x (2x^0.5) = x^-0.5
        final MultivariatePolynomialTerm negative = term(4, Map.of(X, -2.0)).partialDerivative(X);
        assertEquals(-8.0, negative.getCoefficient(), DELTA);
        assertEquals(Map.of(X, -3.0), negative.getVariableToExponentMap());

        final MultivariatePolynomialTerm fractional = term(2, Map.of(X, 0.5)).partialDerivative(X);
        assertEquals(1.0, fractional.getCoefficient(), DELTA);
        assertEquals(Map.of(X, -0.5), fractional.getVariableToExponentMap());
    }

    @Test
    void termIsUnchanged() {
        final MultivariatePolynomialTerm original = term(2, Map.of(X, 3.0));
        original.partialDerivative(X);

        assertEquals(2.0, original.getCoefficient(), DELTA);
        assertEquals(Map.of(X, 3.0), original.getVariableToExponentMap());
    }

    @Test
    void polynomialDropsTermsWithoutTheVariable() {
        // ∂/∂x (x² + 3y + 4) = 2x, which is 2 at (x = 1, y = 2) (this gave 2 + 6 + 4 = 12)
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X, Y), false, List.of(
                term(1, Map.of(X, 2.0)),
                term(3, Map.of(Y, 1.0)),
                term(4, Map.of())));

        final AbstractMultivariateFunction derivative = p.partialDerivative(X);

        assertInstanceOf(MultivariatePolynomial.class, derivative);
        assertEquals("P", derivative.getFuncName());
        assertEquals(2.0, derivative.evaluate(Map.of(X, 1.0)), DELTA);
        assertEquals(-6.0, derivative.evaluate(Map.of(X, -3.0)), DELTA);
    }

    @Test
    void polynomialMixedTerms() {
        // ∂/∂y (x²y³ + 2yz - x) = 3x²y² + 2z; at (1, 2, 5): 12 + 10 = 22
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X, Y, Z), false, List.of(
                term(1, Map.of(X, 2.0, Y, 3.0)),
                term(2, Map.of(Y, 1.0, Z, 1.0)),
                term(-1, Map.of(X, 1.0))));

        assertEquals(22.0, p.partialDerivative(Y).evaluate(Map.of(X, 1.0, Y, 2.0, Z, 5.0)), DELTA);
    }

    @Test
    void polynomialWithoutTheVariableIsZero() {
        // ∂/∂z (x + y) = 0
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X, Y), false, List.of(
                term(1, Map.of(X, 1.0)),
                term(1, Map.of(Y, 1.0))));

        final AbstractMultivariateFunction derivative = p.partialDerivative(Z);

        assertTrue(derivative.isConstant());
        assertEquals(0.0, derivative.evaluate(Map.of()), DELTA);
    }
}
