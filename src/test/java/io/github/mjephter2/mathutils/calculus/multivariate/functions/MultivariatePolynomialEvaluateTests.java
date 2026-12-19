package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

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

    @Test
    void nullValueThrows() {
        // x·y with y mapped to null
        final MultivariatePolynomialTerm term = new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0);
        final Map<Variable, Double> values = new HashMap<>();
        values.put(X, 2.0);
        values.put(Y, null);
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> term.evaluate(values));
        assertEquals("No value for y", error.getMessage());
    }

    @Test
    void smallWholeExponentsMatchMathPow() {
        // x, x², x³ and x⁴ multiplied out agree with Math.pow
        for (final double x : new double[] {-2.5, -1, 0, 0.3, 7, 1e10}) {
            for (int n = 1; n <= 4; n++) {
                assertEquals(Math.pow(x, n), new MultivariatePolynomialTerm(Map.of(X, (double) n), 1.0).evaluate(Map.of(X, x)),
                        Math.abs(Math.pow(x, n)) * 1e-15);
            }
        }
    }

    @Test
    void largePolynomialIsEvaluatedQuickly() {
        // Every term xⁱ·yʲ·zᵏ with 0 ≤ i, j, k < 10 (1,000 terms), evaluated 2,000 times
        final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 10; j++) {
                for (int k = 0; k < 10; k++) {
                    terms.add(new MultivariatePolynomialTerm(Map.of(X, (double) i, Y, (double) j, Z, (double) k), 1.0));
                }
            }
        }
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(X, Y, Z), false, terms);
        // At x = y = z = 1 every term is 1
        assertEquals(1000.0, p.evaluate(Map.of(X, 1.0, Y, 1.0, Z, 1.0)), DELTA);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            double sum = 0;
            for (int n = 0; n < 2_000; n++) {
                sum += p.evaluate(Map.of(X, 0.5, Y, 0.5, Z, 0.5));
            }
            // Each value is (Σ 0.5ⁱ for i < 10)³
            final double side = (1 - Math.pow(0.5, 10)) / 0.5;
            assertEquals(2_000 * side * side * side, sum, 1e-6);
        });
    }
}
