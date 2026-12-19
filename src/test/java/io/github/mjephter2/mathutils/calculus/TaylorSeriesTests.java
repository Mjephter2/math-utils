package io.github.mjephter2.mathutils.calculus;

import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Vector;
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

class TaylorSeriesTests {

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

    private static Function trig(final TrigonometricFunctionType type, final String variable) {
        return TrigonometricFunction.builder().funcName("t" + variable).varName(variable).trigonometricFunctionType(type)
                .innerFunction(polynomial(variable, 0, 1)).build();
    }

    @Nested
    class OneVariable {

        @Test
        void polynomialIsItsOwnTaylorPolynomial() {
            // x³ - 2x + 5 around 1, degree 3
            final PolynomialFunction f = polynomial("x", 5, -2, 0, 1);
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(f, 1, 3);
            for (final double x : new double[] {-3, 0, 0.5, 2, 10}) {
                assertEquals(f.evaluate(x), taylor.evaluate(x), 1e-9);
            }
        }

        @Test
        void lowerDegreeDropsTheHigherPowers() {
            // x³ - 2x + 5 around 0, degree 1: 5 - 2x
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(polynomial("x", 5, -2, 0, 1), 0, 1);
            assertEquals(5.0, taylor.evaluate(0.0), DELTA);
            assertEquals(3.0, taylor.evaluate(1.0), DELTA);
            assertEquals(-15.0, taylor.evaluate(10.0), DELTA);
        }

        @Test
        void sineAroundZero() {
            // x - x³/6 + x⁵/120
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "x"), 0, 5);
            final double x = 0.3;
            assertEquals(x - x * x * x / 6 + Math.pow(x, 5) / 120, taylor.evaluate(x), DELTA);
        }

        @Test
        void cosineAroundAPointOtherThanZero() {
            // around a: cos a - sin a (x - a) - cos a (x - a)² / 2
            final double a = 1.2;
            final double x = 1.5;
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.COSINE, "x"), a, 2);
            final double h = x - a;
            assertEquals(Math.cos(a) - Math.sin(a) * h - Math.cos(a) * h * h / 2, taylor.evaluate(x), DELTA);
        }

        @Test
        void degreeZeroIsTheValueAtTheCenter() {
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "x"), 2, 0);
            assertEquals(Math.sin(2), taylor.evaluate(-100.0), DELTA);
        }

        @Test
        void keepsTheVariableAndNamesItAfterTheFunction() {
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "t"), 0, 3);
            assertEquals("t", taylor.getVarName());
            assertEquals("T3_tt", taylor.getFuncName());
        }

        @Test
        void constantUsesTheVariableX() {
            final Function constant = ConstantFunction.builder().funcName("c").value(3).build();
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(constant, 7, 4);
            assertEquals("x", taylor.getVarName());
            assertEquals(3.0, taylor.evaluate(-1.0), DELTA);
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            // √x has an infinite derivative at 0
            final Function root = new SquareRootFunction("r", "x", polynomial("x", 0, 1));
            assertThrows(ArithmeticException.class, () -> TaylorSeries.taylorPolynomial(root, 0, 1));
        }

        @Test
        void invalidArgumentsAreRejected() {
            final Function sin = trig(TrigonometricFunctionType.SINE, "x");
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(null, 0, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, Double.POSITIVE_INFINITY, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, 0, -1));
        }
    }

    @Nested
    class SeveralVariables {

        private final Variable x = new Variable("x");
        private final Variable y = new Variable("y");
        private final Variable z = new Variable("z");

        private io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction
                polynomial(final List<Variable> variables,
                           final io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm... terms) {
            return new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction(
                    "g", variables, false, List.of(terms));
        }

        private io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm term(
                final double coefficient, final Map<Variable, Double> powers) {
            return new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm(powers, coefficient);
        }

        @Test
        void polynomialIsItsOwnTaylorPolynomial() {
            // x²·y - 3y + 1 around (1, 2), degree 3
            final MultivariateFunction f = polynomial(List.of(x, y),
                    term(1, Map.of(x, 2.0, y, 1.0)), term(-3, Map.of(y, 1.0)), term(1, Map.of()));
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(f, List.of(x, y), Vector.of(1, 2), 3);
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
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(f, List.of(x, y), Vector.of(0, 0), 3);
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
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(f, List.of(x, y), Vector.of(1, 1), 2);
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
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(f, List.of(x, y), Vector.of(2, 3), 0);
            assertEquals(12.0, taylor.evaluate(Map.of(x, 0.0, y, 0.0)), DELTA);
        }

        @Test
        void listedVariableTheFunctionDoesNotHave() {
            final MultivariateFunction f = polynomial(List.of(x), term(1, Map.of(x, 2.0)));
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(f, List.of(x, z), Vector.of(1, 5), 2);
            assertEquals(9.0, taylor.evaluate(Map.of(x, 3.0, z, 100.0)), 1e-9);
            assertEquals("T2_g", taylor.getFuncName());
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            // √x has an infinite derivative at 0
            final MultivariateFunction root = polynomial(List.of(x), term(1, Map.of(x, 0.5)));
            assertThrows(ArithmeticException.class,
                    () -> TaylorSeries.taylorPolynomial(root, List.of(x), Vector.of(0), 1));
        }

        @Test
        void invalidArgumentsAreRejected() {
            final MultivariateFunction f = polynomial(List.of(x, y), term(1, Map.of(x, 1.0, y, 1.0)));
            final Vector center = Vector.of(0, 0);
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(null, List.of(x, y), center, 1));
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(f, null, center, 1));
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(x, y), null, 1));
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(f, Arrays.asList(x, null), center, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(), Vector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(x, x), center, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(x), Vector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(x, y), Vector.of(0), 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(f, List.of(x, y), center, -1));
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void highDegreeOneVariable() {
            // Σ xᵏ/(k+1) for k up to 120, around 0.1 to degree 120
            final double[] coefficients = new double[121];
            for (int k = 0; k <= 120; k++) {
                coefficients[k] = 1.0 / (k + 1);
            }
            final PolynomialFunction f = polynomial("x", coefficients);
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(f, 0.1, 120);
            for (final double x : new double[] {-0.5, 0, 0.3, 0.9}) {
                assertEquals(f.evaluate(x), taylor.evaluate(x), 1e-9);
            }
        }

        @Test
        void manyVariablesAndHighDegree() {
            // (v0 + v1 + v2 + v3)⁸ written out, around (0.5, -0.5, 1, 0) to degree 8
            final List<Variable> variables = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                variables.add(new Variable("v" + i));
            }
            MultivariateFunction sum = new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction(
                    "s", variables, false, variables.stream()
                    .map(v -> new io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm(Map.of(v, 1.0), 1.0))
                    .toList());
            MultivariateFunction power = sum;
            for (int i = 1; i < 8; i++) {
                power = ((io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function) power)
                        .multiply((io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function) sum);
            }
            final MultivariateFunction taylor = TaylorSeries.taylorPolynomial(power, variables, Vector.of(0.5, -0.5, 1, 0), 8);
            final Map<Variable, Double> point = new HashMap<>();
            for (int i = 0; i < 4; i++) {
                point.put(variables.get(i), 0.1 * (i + 1));
            }
            assertEquals(1.0, taylor.evaluate(point), 1e-9);
        }
    }
}
