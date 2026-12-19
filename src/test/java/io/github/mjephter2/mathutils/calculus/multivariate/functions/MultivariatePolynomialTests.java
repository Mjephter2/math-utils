package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

public class MultivariatePolynomialTests {

    @Test
    public void testPartialEvaluation() {
        // P((x, y, z) = x^10.0 * y^1 + 1x^1 * z^2
        final MultivariatePolynomial polynomialFunction = new MultivariatePolynomial(
                "P",
                List.of(new Variable("x"), new Variable("y"), new Variable("z")),
                false,
                List.of(
                        new MultivariatePolynomialTerm(
                                Map.of(new Variable("x"), 10.0, new Variable("y"), 1.0),
                                1.0
                        ),
                        new MultivariatePolynomialTerm(
                                Map.of(new Variable("x"), 1.0, new Variable("z"), 2.0),
                                1.0
                        )
                )
        );

        System.out.println(polynomialFunction);

        // evaluate the function at z=10
        final AbstractMultivariateFunction evaluatedFunction = polynomialFunction.partialEvaluate(Map.of(new Variable("z"), 10.0));
        System.out.println(evaluatedFunction);
    }
}
