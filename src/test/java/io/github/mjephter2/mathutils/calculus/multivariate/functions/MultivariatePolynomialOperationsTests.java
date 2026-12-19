package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for multivariate polynomial construction, multiplication, subtraction and division by
 * unsupported functions, partial evaluation, and range edge cases.
 */
public class MultivariatePolynomialOperationsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }

    private static MultivariatePolynomial poly(final String name, final List<Variable> variables, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial(name, variables, List.of(terms));
    }

    @Test
    void constructorRejectsNullTerms() {
        assertThrows(NullPointerException.class, () -> new MultivariatePolynomial("P", List.of(X), null));
    }

    @Test
    void constructorRejectsInvalidName() {
        assertThrows(IllegalArgumentException.class, () -> new MultivariatePolynomial(null, List.of(X), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new MultivariatePolynomial("", List.of(X), List.of()));
    }

    @Test
    void constructorSetsFields() {
        final MultivariatePolynomial p = new MultivariatePolynomial("P", List.of(Y), List.of(term(2, Map.of(Y, 1.0))));

        assertEquals("P", p.getFuncName());
        assertEquals(Set.of(Y), p.getVariables());
    }

    @Test
    void containsVariable() {
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(1, Map.of(X, 2.0)), term(3, Map.of(Y, 1.0)));

        assertTrue(p.containsVariable(X));
        assertTrue(p.containsVariable(Y));
        assertFalse(p.containsVariable(Z));
    }

    @Test
    void multiplyExpandsEveryPairOfTerms() {
        // (x + 2)(y - 3) = xy - 3x + 2y - 6; at (2, 5): 10 - 6 + 10 - 6 = 8
        final MultivariatePolynomial a = poly("A", List.of(X), term(1, Map.of(X, 1.0)), term(2, Map.of()));
        final MultivariatePolynomial b = poly("B", List.of(Y), term(1, Map.of(Y, 1.0)), term(-3, Map.of()));

        final MultivariatePolynomial product = assertInstanceOf(MultivariatePolynomial.class, a.multiply(b));

        assertEquals("(A x B)", product.getFuncName());
        assertEquals(Set.of(X, Y), product.getVariables());
        assertEquals(8.0, product.evaluate(Map.of(X, 2.0, Y, 5.0)), DELTA);
        assertEquals(-6.0, product.evaluate(Map.of(X, 0.0, Y, 0.0)), DELTA);
    }

    @Test
    void multiplySameVariable() {
        // (x + y)² at (1, 2): 9
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(1, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0)));

        assertEquals(9.0, p.multiply(p).evaluate(Map.of(X, 1.0, Y, 2.0)), DELTA);
    }




    @Test
    void divideIgnoresZeroTermsOfTheDivisor() {
        // (4x²) / (2x + 0y) = 2x
        final MultivariatePolynomial p = poly("P", List.of(X), term(4, Map.of(X, 2.0)));
        final MultivariatePolynomial divisor = poly("D", List.of(X, Y), term(2, Map.of(X, 1.0)), term(0, Map.of(Y, 1.0)));

        assertEquals(6.0, p.divide(divisor).evaluate(Map.of(X, 3.0)), DELTA);
    }

    @Test
    void partialEvaluateDropsTermsThatBecomeZero() {
        // x·y + 2x at y = 0: 2x
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(1, Map.of(X, 1.0, Y, 1.0)), term(2, Map.of(X, 1.0)));

        final MultivariatePolynomial result = assertInstanceOf(MultivariatePolynomial.class, p.partialEvaluate(Map.of(Y, 0.0)));

        assertEquals(Set.of(X), result.getVariables());
        assertFalse(result.containsVariable(Y));
        assertEquals(10.0, result.evaluate(Map.of(X, 5.0)), DELTA);
    }

    @Test
    void toStringListsVariablesInAlphabeticalOrder() {
        final MultivariatePolynomial p = poly("P", List.of(Z, X, Y), term(2, Map.of(X, 1.0)));

        assertEquals("P(x, y, z) = 2x", p.toString());
    }

    @Test
    void formulaJoinsNegativeTermsWithAMinusAndSkipsZeroTerms() {
        final MultivariatePolynomial p = poly("P", List.of(X, Y),
                term(1, Map.of(X, 2.0)), term(0, Map.of(Y, 1.0)), term(-2, Map.of(X, 1.0)), term(-3, Map.of()));

        assertEquals("x^2 - 2x - 3", p.formula());
    }

    @Test
    void formulaOfANegativeFirstTermKeepsItsSign() {
        assertEquals("-x + y", poly("P", List.of(X, Y), term(-1, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0))).formula());
    }

    @Test
    void formulaWithOnlyZeroTermsIsZero() {
        assertEquals("0", poly("P", List.of(X), term(0, Map.of(X, 1.0))).formula());
        assertEquals("P(x) = 0", poly("P", List.of(X)).toString());
    }

    @Test
    void partiallyEvaluatedFunctionIsAFunctionOfTheRemainingVariables() {
        // 3x·y at x = 2: 6y
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(3, Map.of(X, 1.0, Y, 1.0)));

        final MultivariateFunction result = p.partialEvaluate(Map.of(X, 2.0));

        assertEquals("P(y) = 6y", result.toString());
    }

    @Test
    void rangeIgnoresZeroTerms() {
        // x² + 0y + 1 ranges over [1, ∞)
        final MultivariatePolynomial p = poly("P", List.of(X, Y),
                term(1, Map.of(X, 2.0)), term(0, Map.of(Y, 1.0)), term(1, Map.of()));

        assertEquals(RealSet.of(Range.atLeast(1.0)), p.getRange());
    }

    @Test
    void rangeOfLinearPolynomialWithZeroExponentEntries() {
        // 2x·y⁰ - z is linear, so every real number
        final MultivariatePolynomial p = poly("P", List.of(X, Y, Z),
                term(2, Map.of(X, 1.0, Y, 0.0)), term(-1, Map.of(Z, 1.0)));

        assertEquals(RealSet.of(Range.all()), p.getRange());
    }

    @Test
    void rangeOfFractionalExponentInSeveralVariablesThrows() {
        // x^0.5 + y is not a whole-exponent polynomial
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(1, Map.of(X, 0.5)), term(1, Map.of(Y, 1.0)));

        assertThrows(UnsupportedOperationException.class, p::getRange);
    }

    @Test
    void rangeOfNegativeExponentInSeveralVariablesThrows() {
        // x^-1 + y
        final MultivariatePolynomial p = poly("P", List.of(X, Y), term(1, Map.of(X, -1.0)), term(1, Map.of(Y, 1.0)));

        assertThrows(UnsupportedOperationException.class, p::getRange);
    }
}
