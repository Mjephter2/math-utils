package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for evaluating multivariate polynomials whose terms use different variables.
 */
public class MultivariatePolynomialEvaluateTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    @Test
    void termIgnoresValuesOfOtherVariables() {
        // 3x² at (x = 2, y = 5): 12 (this threw a NullPointerException)
        assertEquals(12.0, new MultivariatePolynomialTerm(Map.of(X, 2.0), 3.0).evaluate(Map.of(X, 2.0, Y, 5.0)), DELTA);
    }

    @Test
    void constantTermIgnoresEveryValue() {
        // 7 at (x = 2, y = 5): 7
        assertEquals(7.0, new MultivariatePolynomialTerm(Map.of(), 7.0).evaluate(Map.of(X, 2.0, Y, 5.0)), DELTA);
    }

    @Test
    void termWithEveryVariable() {
        // 2x²y at (x = 3, y = -1): -18
        assertEquals(-18.0, new MultivariatePolynomialTerm(Map.of(X, 2.0, Y, 1.0), 2.0).evaluate(Map.of(X, 3.0, Y, -1.0)), DELTA);
    }

    @Test
    void polynomialWithTermsInDifferentVariables() {
        // x² + 3y + z³ + 4 at (1, 2, -2): 1 + 6 - 8 + 4 = 3
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X, Y, Z), false, List.of(
                new MultivariatePolynomialTerm(Map.of(X, 2.0), 1.0),
                new MultivariatePolynomialTerm(Map.of(Y, 1.0), 3.0),
                new MultivariatePolynomialTerm(Map.of(Z, 3.0), 1.0),
                new MultivariatePolynomialTerm(Map.of(), 4.0)));
        assertEquals(3.0, p.evaluate(Map.of(X, 1.0, Y, 2.0, Z, -2.0)), DELTA);
    }

    @Test
    void fractionalAndNegativeExponents() {
        // x^0.5 · y^-1 at (x = 9, y = 3): 1
        assertEquals(1.0, new MultivariatePolynomialTerm(Map.of(X, 0.5, Y, -1.0), 1.0).evaluate(Map.of(X, 9.0, Y, 3.0, Z, 8.0)), DELTA);
    }

    @Test
    void missingValueThrows() {
        // x·y with only x given
        final MultivariatePolynomialTerm term = new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0);
        assertThrows(IllegalArgumentException.class, () -> term.evaluate(Map.of(X, 2.0)));
        assertThrows(IllegalArgumentException.class, () -> term.evaluate(Map.of(X, 2.0, Z, 1.0)));
    }
}
