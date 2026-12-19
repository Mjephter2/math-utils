package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.RealVector;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MultivariateTaylorSeriesTests {

    private static final double DELTA = 1e-12;

    /** The polynomial in the given variable with the given coefficients, constant term first. */
    private static PolynomialFunction polynomial(final String variable, final double... coefficients) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int i = 0; i < coefficients.length; i++) {
            if (coefficients[i] != 0) {
                terms.add(new PolynomialTerm(coefficients[i], variable, i));
            }
        }
        return new PolynomialFunction(terms, "f", variable);
    }

    private static UnivariateFunction trig(final TrigonometricFunctionType type, final String variable) {
        return TrigonometricFunction.builder().funcName("t" + variable).varName(variable).trigonometricFunctionType(type)
                .innerFunction(polynomial(variable, 0, 1)).build();
    }
    @Nested
    class SeveralVariables {

        private final Variable x = new Variable("x");
        private final Variable y = new Variable("y");
        private final Variable z = new Variable("z");

        private MultivariatePolynomial
                polynomial(final List<Variable> variables,
                           final MultivariatePolynomialTerm... terms) {
            return new MultivariatePolynomial(
                    "g", variables, false, List.of(terms));
        }

        private MultivariatePolynomialTerm term(
                final double coefficient, final Map<Variable, Double> powers) {
            return new MultivariatePolynomialTerm(powers, coefficient);
        }

        @Test
        void polynomialIsItsOwnTaylorPolynomial() {
            // x²·y - 3y + 1 around (1, 2), degree 3
            final MultivariateFunction f = polynomial(List.of(x, y),
                    term(1, Map.of(x, 2.0, y, 1.0)), term(-3, Map.of(y, 1.0)), term(1, Map.of()));
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), RealVector.of(1, 2), 3);
            for (final double[] p : new double[][] {{0, 0}, {1, 2}, {-2, 3}, {4, -1}}) {
                final Map<Variable, Double> point = Map.of(x, p[0], y, p[1]);
                assertEquals(f.evaluate(point), taylor.evaluate(point), 1e-9);
            }
        }

        @Test
        void productOfSineAndCosineAroundZero() {
            // sin x · cos y ≈ x - x³/6 - x·y²/2
            final MultivariateFunction f = MultivariateFunctions.product(
                    trig(TrigonometricFunctionType.SINE, "x"), trig(TrigonometricFunctionType.COSINE, "y"));
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), RealVector.of(0, 0), 3);
            final double a = 0.2;
            final double b = -0.3;
            assertEquals(a - a * a * a / 6 - a * b * b / 2, taylor.evaluate(Map.of(x, a, y, b)), DELTA);
        }

        @Test
        void compositionAroundAPointOtherThanZero() {
            // sin(x·y) around (1, 1), degree 2, compared with its exact second-order expansion
            final MultivariateFunction xy = polynomial(List.of(x, y), term(1, Map.of(x, 1.0, y, 1.0)));
            final MultivariateFunction f = MultivariateFunctions.compose(trig(TrigonometricFunctionType.SINE, "u"),
                    Map.of(new Variable("u"), xy));
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), RealVector.of(1, 1), 2);
            final double h = 0.1;
            final double k = -0.2;
            final double s = Math.sin(1);
            final double c = Math.cos(1);
            // f = sin 1 + cos 1 (h + k) + ½(-sin 1 h² + 2(cos 1 - sin 1) h k - sin 1 k²)
            final double expected = s + c * (h + k) + 0.5 * (-s * h * h + 2 * (c - s) * h * k - s * k * k);
            assertEquals(expected, taylor.evaluate(Map.of(x, 1 + h, y, 1 + k)), DELTA);
        }

        @Test
        void degreeZeroIsTheValueAtTheCenter() {
            final MultivariateFunction f = polynomial(List.of(x, y), term(1, Map.of(x, 2.0, y, 1.0)));
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), RealVector.of(2, 3), 0);
            assertEquals(12.0, taylor.evaluate(Map.of(x, 0.0, y, 0.0)), DELTA);
        }

        @Test
        void listedVariableTheFunctionDoesNotHave() {
            final MultivariateFunction f = polynomial(List.of(x), term(1, Map.of(x, 2.0)));
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, z), RealVector.of(1, 5), 2);
            assertEquals(9.0, taylor.evaluate(Map.of(x, 3.0, z, 100.0)), 1e-9);
            assertEquals("T2_g", taylor.getFuncName());
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            // √x has an infinite derivative at 0
            final MultivariateFunction root = polynomial(List.of(x), term(1, Map.of(x, 0.5)));
            assertThrows(ArithmeticException.class,
                    () -> MultivariateTaylorSeries.taylorPolynomial(root, List.of(x), RealVector.of(0), 1));
        }

        @Test
        void invalidArgumentsAreRejected() {
            final MultivariateFunction f = polynomial(List.of(x, y), term(1, Map.of(x, 1.0, y, 1.0)));
            final RealVector center = RealVector.of(0, 0);
            assertThrows(NullPointerException.class, () -> MultivariateTaylorSeries.taylorPolynomial(null, List.of(x, y), center, 1));
            assertThrows(NullPointerException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, null, center, 1));
            assertThrows(NullPointerException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), null, 1));
            assertThrows(NullPointerException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, Arrays.asList(x, null), center, 1));
            assertThrows(IllegalArgumentException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(), RealVector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, x), center, 1));
            assertThrows(IllegalArgumentException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(x), RealVector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), RealVector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> MultivariateTaylorSeries.taylorPolynomial(f, List.of(x, y), center, -1));
        }
    }
    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void manyVariablesAndHighDegree() {
            // (v0 + v1 + v2 + v3)⁸ written out, around (0.5, -0.5, 1, 0) to degree 8
            final List<Variable> variables = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                variables.add(new Variable("v" + i));
            }
            MultivariateFunction sum = new MultivariatePolynomial(
                    "s", variables, false, variables.stream()
                    .map(v -> new MultivariatePolynomialTerm(Map.of(v, 1.0), 1.0))
                    .toList());
            MultivariateFunction power = sum;
            for (int i = 1; i < 8; i++) {
                power = ((AbstractMultivariateFunction) power)
                        .multiply((AbstractMultivariateFunction) sum);
            }
            final MultivariateFunction taylor = MultivariateTaylorSeries.taylorPolynomial(power, variables, RealVector.of(0.5, -0.5, 1, 0), 8);
            final Map<Variable, Double> point = new HashMap<>();
            for (int i = 0; i < 4; i++) {
                point.put(variables.get(i), 0.1 * (i + 1));
            }
            assertEquals(1.0, taylor.evaluate(point), 1e-9);
        }
    }
}
