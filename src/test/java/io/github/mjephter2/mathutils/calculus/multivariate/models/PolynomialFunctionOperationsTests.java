package io.github.mjephter2.mathutils.calculus.multivariate.models;

import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.core.Range;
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
public class PolynomialFunctionOperationsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    private static PolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new PolynomialTerm(exponents, coefficient);
    }

    private static PolynomialFunction poly(final String name, final List<Variable> variables, final PolynomialTerm... terms) {
        return new PolynomialFunction(name, variables, false, List.of(terms));
    }

    @Test
    void constructorRejectsNullTerms() {
        assertThrows(NullPointerException.class, () -> new PolynomialFunction("P", List.of(X), false, null));
    }

    @Test
    void constructorRejectsInvalidName() {
        assertThrows(IllegalArgumentException.class, () -> new PolynomialFunction(null, List.of(X), false, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PolynomialFunction("", List.of(X), false, List.of()));
    }

    @Test
    void constructorSetsFields() {
        final PolynomialFunction p = new PolynomialFunction("P", List.of(Y), true, List.of(term(2, Map.of(Y, 1.0))));

        assertEquals("P", p.getFuncName());
        assertTrue(p.isIndefiniteIntegral());
        assertEquals(Set.of(Y), p.getVariables());
    }

    @Test
    void containsVariable() {
        final PolynomialFunction p = poly("P", List.of(X, Y), term(1, Map.of(X, 2.0)), term(3, Map.of(Y, 1.0)));

        assertTrue(p.containsVariable(X));
        assertTrue(p.containsVariable(Y));
        assertFalse(p.containsVariable(Z));
    }

    @Test
    void multiplyExpandsEveryPairOfTerms() {
        // (x + 2)(y - 3) = xy - 3x + 2y - 6; at (2, 5): 10 - 6 + 10 - 6 = 8
        final PolynomialFunction a = poly("A", List.of(X), term(1, Map.of(X, 1.0)), term(2, Map.of()));
        final PolynomialFunction b = poly("B", List.of(Y), term(1, Map.of(Y, 1.0)), term(-3, Map.of()));

        final PolynomialFunction product = assertInstanceOf(PolynomialFunction.class, a.multiply(b));

        assertEquals("(A x B)", product.getFuncName());
        assertEquals(Set.of(X, Y), product.getVariables());
        assertEquals(8.0, product.evaluate(Map.of(X, 2.0, Y, 5.0)), DELTA);
        assertEquals(-6.0, product.evaluate(Map.of(X, 0.0, Y, 0.0)), DELTA);
    }

    @Test
    void multiplySameVariable() {
        // (x + y)² at (1, 2): 9
        final PolynomialFunction p = poly("P", List.of(X, Y), term(1, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0)));

        assertEquals(9.0, p.multiply(p).evaluate(Map.of(X, 1.0, Y, 2.0)), DELTA);
    }

    @Test
    void multiplyByConstantFunctionThrows() {
        final PolynomialFunction p = poly("P", List.of(X), term(1, Map.of(X, 1.0)));

        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> p.multiply(new ConstantFunction(2.0, "c", false)));
        assertEquals("Multivariate polynomial multiplication with function type "
                + ConstantFunction.class.getName() + " not supported", e.getMessage());
    }

    @Test
    void subtractConstantFunctionThrows() {
        final PolynomialFunction p = poly("P", List.of(X), term(1, Map.of(X, 1.0)));

        final UnsupportedOperationException e = assertThrows(UnsupportedOperationException.class,
                () -> p.subtract(new ConstantFunction(2.0, "c", false)));
        assertEquals("Multivariate polynomial subtraction with function type "
                + ConstantFunction.class.getName() + " not supported", e.getMessage());
    }

    @Test
    void divideByUnsupportedFunctionThrows() {
        final PolynomialFunction p = poly("P", List.of(X), term(1, Map.of(X, 1.0)));
        final Function other = new Function("f", List.of(X),
                io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType.POLYNOMIAL, false) {
            public boolean containsVariable(final Variable variable) { return false; }
            public boolean isConstant() { return false; }
            public Map<Variable, RealSet> getDomain() { return Map.of(); }
            public RealSet getRange() { return RealSet.empty(); }
            public Function simplify() { return this; }
            public Function partialEvaluate(final Map<Variable, Double> values) { return this; }
            public double evaluate(final Map<Variable, Double> values) { return 0.0; }
            public Function partialDerivative(final Variable variable) { return this; }
            public Function add(final Function f) { return this; }
            public Function subtract(final Function f) { return this; }
            public Function multiply(final Function f) { return this; }
            public Function divide(final Function f) { return this; }
        };

        final UnsupportedOperationException e =
                assertThrows(UnsupportedOperationException.class, () -> p.divide(other));
        assertTrue(e.getMessage().startsWith("Multivariate polynomial division by function type"));
    }

    @Test
    void divideIgnoresZeroTermsOfTheDivisor() {
        // (4x²) / (2x + 0y) = 2x
        final PolynomialFunction p = poly("P", List.of(X), term(4, Map.of(X, 2.0)));
        final PolynomialFunction divisor = poly("D", List.of(X, Y), term(2, Map.of(X, 1.0)), term(0, Map.of(Y, 1.0)));

        assertEquals(6.0, p.divide(divisor).evaluate(Map.of(X, 3.0)), DELTA);
    }

    @Test
    void partialEvaluateDropsTermsThatBecomeZero() {
        // x·y + 2x at y = 0: 2x
        final PolynomialFunction p = poly("P", List.of(X, Y), term(1, Map.of(X, 1.0, Y, 1.0)), term(2, Map.of(X, 1.0)));

        final PolynomialFunction result = assertInstanceOf(PolynomialFunction.class, p.partialEvaluate(Map.of(Y, 0.0)));

        assertEquals(Set.of(X), result.getVariables());
        assertFalse(result.containsVariable(Y));
        assertEquals(10.0, result.evaluate(Map.of(X, 5.0)), DELTA);
    }

    @Test
    void toStringListsVariablesInAlphabeticalOrder() {
        final PolynomialFunction p = poly("P", List.of(Z, X, Y), term(2, Map.of(X, 1.0)));

        assertEquals("P(x, y, z) = 2.0 * x^1.0", p.toString());
    }

    @Test
    void partiallyEvaluatedFunctionIsAFunctionOfTheRemainingVariables() {
        // 3x·y at x = 2: 6y
        final PolynomialFunction p = poly("P", List.of(X, Y), term(3, Map.of(X, 1.0, Y, 1.0)));

        final Function result = p.partialEvaluate(Map.of(X, 2.0));

        assertEquals("P(y) = 6.0 * y^1.0", result.toString());
    }

    @Test
    void rangeIgnoresZeroTerms() {
        // x² + 0y + 1 ranges over [1, ∞)
        final PolynomialFunction p = poly("P", List.of(X, Y),
                term(1, Map.of(X, 2.0)), term(0, Map.of(Y, 1.0)), term(1, Map.of()));

        assertEquals(RealSet.of(Range.atLeast(1.0)), p.getRange());
    }

    @Test
    void rangeOfLinearPolynomialWithZeroExponentEntries() {
        // 2x·y⁰ - z is linear, so every real number
        final PolynomialFunction p = poly("P", List.of(X, Y, Z),
                term(2, Map.of(X, 1.0, Y, 0.0)), term(-1, Map.of(Z, 1.0)));

        assertEquals(RealSet.of(Range.all()), p.getRange());
    }

    @Test
    void rangeOfFractionalExponentInSeveralVariablesThrows() {
        // x^0.5 + y is not a whole-exponent polynomial
        final PolynomialFunction p = poly("P", List.of(X, Y), term(1, Map.of(X, 0.5)), term(1, Map.of(Y, 1.0)));

        assertThrows(UnsupportedOperationException.class, p::getRange);
    }

    @Test
    void rangeOfNegativeExponentInSeveralVariablesThrows() {
        // x^-1 + y
        final PolynomialFunction p = poly("P", List.of(X, Y), term(1, Map.of(X, -1.0)), term(1, Map.of(Y, 1.0)));

        assertThrows(UnsupportedOperationException.class, p::getRange);
    }
}
