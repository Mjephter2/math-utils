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
 * Tests for adding and subtracting multivariate polynomials, which combine like terms.
 * Every term here uses both x and y, so the polynomials can be evaluated at (x, y).
 */
public class MultivariatePolynomialAddTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-9;

    /** c · x^a · y^b */
    private static MultivariatePolynomialTerm term(final double c, final double a, final double b) {
        return new MultivariatePolynomialTerm(Map.of(X, a, Y, b), c);
    }

    private static MultivariatePolynomial poly(final String name, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial(name, List.of(X, Y), false, List.of(terms));
    }

    private static double at(final AbstractMultivariateFunction f, final double x, final double y) {
        return f.evaluate(Map.of(X, x, Y, y));
    }

    @Test
    public void addingUnlikeTermsKeepsBoth() {
        // P = xy, Q = x²y² -> P + Q = xy + x²y²
        final AbstractMultivariateFunction sum = poly("P", term(1, 1, 1)).add(poly("Q", term(1, 2, 2)));
        // (2, 3): 6 + 36 = 42
        assertEquals(42.0, at(sum, 2, 3), DELTA);
        // (-1, 1): -1 + 1 = 0
        assertEquals(0.0, at(sum, -1, 1), DELTA);
    }

    @Test
    public void addingLikeTermsCombinesCoefficients() {
        // P = 2xy, Q = 3xy -> P + Q = 5xy
        final AbstractMultivariateFunction sum = poly("P", term(2, 1, 1)).add(poly("Q", term(3, 1, 1)));
        // (2, 3): 5·6 = 30
        assertEquals(30.0, at(sum, 2, 3), DELTA);
        assertEquals(5.0, at(sum, 1, 1), DELTA);
    }

    @Test
    public void addingMixedLikeAndUnlikeTerms() {
        // P = 2xy + x²y, Q = 3xy + xy² -> P + Q = 5xy + x²y + xy²
        final AbstractMultivariateFunction sum = poly("P", term(2, 1, 1), term(1, 2, 1))
                .add(poly("Q", term(3, 1, 1), term(1, 1, 2)));
        // (2, 3): 30 + 12 + 18 = 60
        assertEquals(60.0, at(sum, 2, 3), DELTA);
        // (1, -1): -5 - 1 + 1 = -5
        assertEquals(-5.0, at(sum, 1, -1), DELTA);
    }

    @Test
    public void addingAZeroCoefficientTermChangesNothing() {
        // P = xy, Q = 0·x²y² -> P + Q = xy
        final AbstractMultivariateFunction sum = poly("P", term(1, 1, 1)).add(poly("Q", term(0, 2, 2)));
        assertEquals(6.0, at(sum, 2, 3), DELTA);
    }

    @Test
    public void likeTermsCancellingGiveZero() {
        // P = 4xy, Q = -4xy -> P + Q = 0
        final AbstractMultivariateFunction sum = poly("P", term(4, 1, 1)).add(poly("Q", term(-4, 1, 1)));
        assertEquals(0.0, at(sum, 2, 3), DELTA);
        assertEquals(0.0, at(sum, -7, 0.5), DELTA);
    }

    @Test
    public void addingDoesNotChangeTheOperands() {
        final MultivariatePolynomial p = poly("P", term(2, 1, 1));
        final MultivariatePolynomial q = poly("Q", term(3, 1, 1));
        p.add(q);
        assertEquals(12.0, at(p, 2, 3), DELTA);
        assertEquals(18.0, at(q, 2, 3), DELTA);
    }

    @Test
    public void sumIsNamedAfterBothOperands() {
        assertEquals("(P + Q)", poly("P", term(1, 1, 1)).add(poly("Q", term(1, 2, 2))).getFuncName());
    }

    @Test
    public void sumHasTheVariablesOfBothOperands() {
        // P(x, y) = xy, Q(x, z) = xz -> P + Q uses x, y, z
        final MultivariatePolynomial p = poly("P", term(1, 1, 1));
        final MultivariatePolynomial q = new MultivariatePolynomial("Q", List.of(X, Z), false,
                List.of(new MultivariatePolynomialTerm(Map.of(X, 1.0, Z, 1.0), 1.0)));
        assertEquals(Set.of(X, Y, Z), p.add(q).getVariables());
    }

    @Test
    public void subtractingCombinesLikeTerms() {
        // P = 5xy + x²y², Q = 2xy -> P - Q = 3xy + x²y²
        final AbstractMultivariateFunction difference = poly("P", term(5, 1, 1), term(1, 2, 2)).subtract(poly("Q", term(2, 1, 1)));
        // (2, 3): 18 + 36 = 54
        assertEquals(54.0, at(difference, 2, 3), DELTA);
        assertEquals("(P - Q)", difference.getFuncName());
    }

    @Test
    public void subtractingItselfGivesZero() {
        final MultivariatePolynomial p = poly("P", term(5, 1, 1), term(-2, 2, 3));
        final AbstractMultivariateFunction difference = p.subtract(p);
        assertEquals(0.0, at(difference, 2, 3), DELTA);
        assertEquals(0.0, at(difference, -1.5, 4), DELTA);
    }

    @Test
    public void addingANonPolynomialThrows() {
        final MultivariatePolynomial p = poly("P", term(1, 1, 1));
        assertThrows(UnsupportedOperationException.class, () -> p.add(new MultivariateConstant(2.0, "C", false)));
    }
}
