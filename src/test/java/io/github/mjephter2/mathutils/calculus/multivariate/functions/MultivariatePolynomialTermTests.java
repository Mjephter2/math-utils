package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for multivariate polynomial terms: the default term, multiplication, addition of unlike
 * terms and the text form.
 */
public class MultivariatePolynomialTermTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double DELTA = 1e-9;

    private static MultivariatePolynomialTerm term(final double coefficient, final Map<Variable, Double> exponents) {
        return new MultivariatePolynomialTerm(exponents, coefficient);
    }


    @Test
    void multiplyAddsExponentsAndMultipliesCoefficients() {
        // 2x²y · 3xy³ = 6x³y⁴
        final MultivariatePolynomialTerm product = term(2, Map.of(X, 2.0, Y, 1.0)).multiply(term(3, Map.of(X, 1.0, Y, 3.0)));

        assertEquals(6.0, product.getCoefficient(), DELTA);
        assertEquals(Map.of(X, 3.0, Y, 4.0), product.getVariableToExponentMap());
    }

    @Test
    void multiplyKeepsVariablesFromEitherTerm() {
        // 2x · -4y = -8xy
        final MultivariatePolynomialTerm product = term(2, Map.of(X, 1.0)).multiply(term(-4, Map.of(Y, 1.0)));

        assertEquals(-8.0, product.getCoefficient(), DELTA);
        assertEquals(Map.of(X, 1.0, Y, 1.0), product.getVariableToExponentMap());
    }

    @Test
    void multiplyByConstantTerm() {
        // 5 · 3x² = 15x²
        final MultivariatePolynomialTerm product = term(5, Map.of()).multiply(term(3, Map.of(X, 2.0)));

        assertEquals(15.0, product.getCoefficient(), DELTA);
        assertEquals(Map.of(X, 2.0), product.getVariableToExponentMap());
    }

    @Test
    void addLikeTermsCombinesCoefficients() {
        final List<MultivariatePolynomialTerm> sum = term(2, Map.of(X, 1.0)).add(term(3, Map.of(X, 1.0)));

        assertEquals(1, sum.size());
        assertEquals(5.0, sum.get(0).getCoefficient(), DELTA);
    }

    @Test
    void addUnlikeTermsKeepsBoth() {
        final MultivariatePolynomialTerm a = term(2, Map.of(X, 1.0));
        final MultivariatePolynomialTerm b = term(3, Map.of(Y, 1.0));
        final List<MultivariatePolynomialTerm> sum = a.add(b);

        assertEquals(2, sum.size());
        assertSame(a, sum.get(0));
        assertSame(b, sum.get(1));
    }

    @Test
    void containsVariable() {
        final MultivariatePolynomialTerm term = term(2, Map.of(X, 1.0));

        assertTrue(term.containsVariable(X));
        assertFalse(term.containsVariable(Y));
    }

    @Test
    void toStringOfConstant() {
        assertEquals("4.5", term(4.5, Map.of()).toString());
    }

    @Test
    void toStringOfZeroCoefficient() {
        assertEquals("0", term(0, Map.of(X, 2.0)).toString());
    }

    @Test
    void toStringWithCoefficientOneLeavesItOut() {
        assertEquals("x^2y", term(1, Map.of(X, 2.0, Y, 1.0)).toString());
    }

    @Test
    void toStringWithOtherCoefficient() {
        assertEquals("-3x", term(-3, Map.of(X, 1.0)).toString());
    }

    @Test
    void toStringSkipsZeroExponents() {
        assertEquals("2y^3", term(2, Map.of(X, 0.0, Y, 3.0)).toString());
    }

    @Test
    void toStringWithMinusOneShowsOnlyTheSign() {
        assertEquals("-xy^2", term(-1, Map.of(X, 1.0, Y, 2.0)).toString());
    }

    @Test
    void toStringKeepsFractionsAndNegativeExponents() {
        assertEquals("0.5x^-1y^1.5", term(0.5, Map.of(X, -1.0, Y, 1.5)).toString());
    }

    @Test
    void toStringJoinsLongerVariableNamesWithADot() {
        final Variable x1 = new Variable("x_1");
        final Variable x2 = new Variable("x_2");
        assertEquals("3x_1·x_2^2", term(3, Map.of(x1, 1.0, x2, 2.0)).toString());
    }

    @Test
    void toStringWithOnlyZeroExponentsIsTheCoefficient() {
        assertEquals("2", term(2, Map.of(X, 0.0)).toString());
    }

    @Test
    void toStringOfAVeryLargeCoefficientUsesScientificNotation() {
        assertEquals("1.0E20x", term(1e20, Map.of(X, 1.0)).toString());
    }

    @Test
    void toStringOfATermWithManyVariables() {
        final Map<Variable, Double> exponents = new java.util.TreeMap<>();
        final StringBuilder expected = new StringBuilder("2");
        for (int i = 0; i < 1_000; i++) {
            final Variable variable = new Variable(String.format("v_%04d", i));
            exponents.put(variable, 2.0);
            expected.append(i == 0 ? "" : "·").append(variable.getName()).append("^2");
        }
        assertEquals(expected.toString(), term(2, exponents).toString());
    }
}
