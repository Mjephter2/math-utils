package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for dividing a multivariate polynomial by a constant or by a single term.
 */
public class MultivariatePolynomialDivideTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }

    private static MultivariatePolynomial poly(final String name, final List<Variable> variables, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial(name, variables, false, List.of(terms));
    }

    private static double at(final AbstractMultivariateFunction f, final double x, final double y) {
        return f.evaluate(Map.of(X, x, Y, y));
    }

    /** 6x²y + 3xy² */
    private static MultivariatePolynomial sixX2YPlusThreeXY2() {
        return poly("P", List.of(X, Y), term(6, Map.of(X, 2.0, Y, 1.0)), term(3, Map.of(X, 1.0, Y, 2.0)));
    }

    @Test
    void byAConstantFunction() {
        // (6x²y + 3xy²) / 3 = 2x²y + xy²; at (2, 1): 8 + 2 = 10
        final AbstractMultivariateFunction quotient = sixX2YPlusThreeXY2().divide(new MultivariateConstant(3.0, "C", false));
        assertEquals(10.0, at(quotient, 2, 1), DELTA);
    }

    @Test
    void byAConstantPolynomial() {
        // (6x²y + 3xy²) / (-3) = -2x²y - xy²; at (2, 1): -10
        final AbstractMultivariateFunction quotient = sixX2YPlusThreeXY2().divide(poly("Q", List.of(), term(-3, Map.of())));
        assertEquals(-10.0, at(quotient, 2, 1), DELTA);
    }

    @Test
    void byASingleTerm() {
        // (6x²y + 3xy²) / (3xy) = 2x + y; at (2, 5): 9, at (-1, 4): 2
        final AbstractMultivariateFunction quotient = sixX2YPlusThreeXY2().divide(poly("Q", List.of(X, Y), term(3, Map.of(X, 1.0, Y, 1.0))));
        assertEquals(9.0, at(quotient, 2, 5), DELTA);
        assertEquals(2.0, at(quotient, -1, 4), DELTA);
    }

    @Test
    void exponentReachingZeroDropsTheVariable() {
        // 4xy / (2y) = 2x: no y left, so x alone is enough to evaluate it
        final AbstractMultivariateFunction quotient = poly("P", List.of(X, Y), term(4, Map.of(X, 1.0, Y, 1.0)))
                .divide(poly("Q", List.of(Y), term(2, Map.of(Y, 1.0))));
        assertEquals(6.0, quotient.evaluate(Map.of(X, 3.0)), DELTA);
    }

    @Test
    void negativeExponentsStay() {
        // x / x² = x^-1; at x = 4: 0.25
        final AbstractMultivariateFunction quotient = poly("P", List.of(X), term(1, Map.of(X, 1.0)))
                .divide(poly("Q", List.of(X), term(1, Map.of(X, 2.0))));
        assertEquals(0.25, quotient.evaluate(Map.of(X, 4.0)), DELTA);
    }

    @Test
    void divisorVariablesJoinTheVariableSet() {
        // x / z = x · z^-1 uses x and z
        final AbstractMultivariateFunction quotient = poly("P", List.of(X), term(1, Map.of(X, 1.0)))
                .divide(poly("Q", List.of(Z), term(1, Map.of(Z, 1.0))));
        assertEquals(Set.of(X, Z), quotient.getVariables());
        assertEquals(0.5, quotient.evaluate(Map.of(X, 1.0, Z, 2.0)), DELTA);
    }

    @Test
    void zeroCoefficientTermsInTheDivisorAreIgnored() {
        // (6x²y + 3xy²) / (3xy + 0x²) = 2x + y
        final AbstractMultivariateFunction quotient = sixX2YPlusThreeXY2().divide(poly("Q", List.of(X, Y),
                term(3, Map.of(X, 1.0, Y, 1.0)), term(0, Map.of(X, 2.0))));
        assertEquals(9.0, at(quotient, 2, 5), DELTA);
    }

    @Test
    void quotientIsNamedAfterBothSides() {
        assertEquals("(P / C)", sixX2YPlusThreeXY2().divide(new MultivariateConstant(3.0, "C", false)).getFuncName());
    }

    @Test
    void dividendIsUnchanged() {
        final MultivariatePolynomial p = sixX2YPlusThreeXY2();
        p.divide(new MultivariateConstant(3.0, "C", false));
        assertEquals(30.0, at(p, 2, 1), DELTA);
    }

    @Test
    void byZeroThrows() {
        final MultivariatePolynomial p = sixX2YPlusThreeXY2();
        assertThrows(ArithmeticException.class, () -> p.divide(new MultivariateConstant(0.0, "C", false)));
        assertThrows(ArithmeticException.class, () -> p.divide(poly("Q", List.of(X), term(0, Map.of(X, 1.0)))));
        assertThrows(ArithmeticException.class, () -> p.divide(poly("Q", List.of(X))));
    }

    @Test
    void byAPolynomialWithSeveralTermsThrows() {
        // (6x²y + 3xy²) / (x + y)
        final MultivariatePolynomial divisor = poly("Q", List.of(X, Y), term(1, Map.of(X, 1.0)), term(1, Map.of(Y, 1.0)));
        assertThrows(UnsupportedOperationException.class, () -> sixX2YPlusThreeXY2().divide(divisor));
    }
}
