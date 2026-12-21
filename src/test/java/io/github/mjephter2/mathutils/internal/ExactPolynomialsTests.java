package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExactPolynomialsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");

    private static MultivariatePolynomial polynomial(final double coefficient, final Map<Variable, Double> powers) {
        return new MultivariatePolynomial("p", new ArrayList<>(powers.keySet()),
                List.of(new MultivariatePolynomialTerm(powers, coefficient)));
    }

    private static PolynomialFunction outer(final double coefficient, final int power) {
        return new PolynomialFunction(List.of(new PolynomialTerm(coefficient, "u", power)), "o", "u");
    }

    @Test
    void readsEachTermWithExactCoefficients() {
        assertEquals(Optional.of(Map.of(Map.of(X, 2), ExactNumber.fraction(1, 3), Map.of(X, 1, Y, 1),
                        ExactNumber.of(-2), Map.of(), ExactNumber.fraction(5, 2))),
                ExactPolynomials.of(Functions.parse("x^2/3 - 2x y + 2.5")));
    }

    @Test
    void multipliesOutPowersAndProducts() {
        assertEquals(Optional.of(Map.of(Map.of(X, 2), ExactNumber.ONE, Map.of(X, 1, Y, 1), ExactNumber.of(2),
                        Map.of(Y, 2), ExactNumber.ONE)),
                ExactPolynomials.of(Functions.parse("(x + y)^2")));
        assertEquals(Optional.of(Map.of()), ExactPolynomials.of(Functions.parse("(x + y)(x - y) - x^2 + y^2")));
    }

    @Test
    void readsZeroAsTheEmptyPolynomial() {
        assertEquals(Optional.of(Map.of()), ExactPolynomials.of(MultivariateFunctions.constant(0)));
        assertEquals(Optional.of(Map.of()), ExactPolynomials.of(polynomial(1, Map.of(X, 1.0)).partialDerivative(Y)));
    }

    @Test
    void leavesOutPowersOfZero() {
        assertEquals(Optional.of(Map.of(Map.of(X, 1), ExactNumber.of(3))),
                ExactPolynomials.of(polynomial(3, Map.of(X, 1.0, Y, 0.0))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"pi x", "x + e", "sin(x)", "1/x", "x/y", "x/(y + 1)", "sqrt(x)", "x^0.5 y", "2^x",
        "(x + 1)^61", "x^30 y^31", "(x^40 + 1)^3", "sin(x + y)"})
    void givesNothingForOtherFunctions(final String text) {
        assertEquals(Optional.empty(), ExactPolynomials.of(Functions.parse(text)));
    }

    @Test
    void givesNothingForTermsItCannotHold() {
        assertEquals(Optional.empty(), ExactPolynomials.of(polynomial(Math.PI, Map.of(X, 1.0))));
        assertEquals(Optional.empty(), ExactPolynomials.of(polynomial(1, Map.of(X, -1.0))));
        assertEquals(Optional.empty(), ExactPolynomials.of(polynomial(1, Map.of(X, 1.5))));
        assertEquals(Optional.empty(), ExactPolynomials.of(polynomial(1, Map.of(X, 61.0))));
        assertEquals(Optional.empty(), ExactPolynomials.of(MultivariateFunctions.compose(outer(Math.PI, 2),
                Functions.parse("x"))));
        assertEquals(Optional.empty(), ExactPolynomials.of(MultivariateFunctions.compose(outer(1, 61),
                Functions.parse("x"))));
        assertEquals(Optional.empty(), ExactPolynomials.of(MultivariateFunctions.compose(outer(1, 2),
                Functions.parse("sin(x)"))));
        assertEquals(Optional.empty(), ExactPolynomials.of(Functions.parse("sin(x) + x")));
        assertEquals(Optional.empty(), ExactPolynomials.of(Functions.parseUnivariate("sin(x)")));
        assertEquals(Optional.empty(), ExactPolynomials.of(new CombinedFunction(CombinedFunction.Operation.DIVIDE,
                Functions.parse("x"), MultivariateFunctions.constant(0))));
        assertEquals(Optional.empty(), ExactPolynomials.of(Functions.parse("x + sin(x)")));
    }

    @Test
    void readsAPolynomialOfOneVariableWithItsArgumentPutIn() {
        final MultivariateFunction function = MultivariateFunctions.compose(
                new PolynomialFunction(List.of(new PolynomialTerm(2, "u", 2), new PolynomialTerm(1, "u", 0)), "o", "u"),
                Functions.parse("x - y"));
        assertEquals(Optional.of(Map.of(Map.of(X, 2), ExactNumber.of(2), Map.of(X, 1, Y, 1), ExactNumber.of(-4),
                        Map.of(Y, 2), ExactNumber.of(2), Map.of(), ExactNumber.ONE)),
                ExactPolynomials.of(function));
    }

    @Test
    @Timeout(10)
    void givesNothingPastTheMostTerms() {
        // Six variables to the 12th power have 6,188 terms.
        assertEquals(Optional.empty(), ExactPolynomials.of(Functions.parse("(a + b + c + d + f + g)^12")));
        // A polynomial written out with more terms than that.
        final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
        final List<Variable> variables = new ArrayList<>();
        for (int k = 0; k <= ExactPolynomials.MAX_TERMS; k++) {
            final Variable variable = new Variable("v" + k);
            variables.add(variable);
            terms.add(new MultivariatePolynomialTerm(Map.of(variable, 1.0), 1.0));
        }
        assertEquals(Optional.empty(), ExactPolynomials.of(new MultivariatePolynomial("p", variables, terms)));
        // u^11 + u^10 of a sum of six variables: each power fits, their sum does not.
        final MultivariateFunction sum = MultivariateFunctions.compose(new PolynomialFunction(
                List.of(new PolynomialTerm(1, "u", 11), new PolynomialTerm(1, "u", 10)), "o", "u"),
                Functions.parse("a + b + c + d + f + g"));
        assertEquals(Optional.empty(), ExactPolynomials.of(sum));
    }

    @Test
    @Timeout(5)
    void readsALargePolynomialQuickly() {
        final Optional<Map<Map<Variable, Integer>, ExactNumber>> result = ExactPolynomials.of(Functions.parse("(x + y + 1)^40"));
        assertEquals(861, result.orElseThrow().size());
    }
}
