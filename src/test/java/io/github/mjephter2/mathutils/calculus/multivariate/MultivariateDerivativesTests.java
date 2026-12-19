package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.Matrix;
import io.github.mjephter2.mathutils.linalg.RealVector;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultivariateDerivativesTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final Variable U = new Variable("u");
    private static final List<Variable> XY_ORDER = List.of(X, Y);
    private static final double DELTA = 1e-12;

    /** f(x, y) = x²·y */
    private static final MultivariatePolynomial X2Y = polynomial("f", List.of(X, Y), new MultivariatePolynomialTerm(Map.of(X, 2.0, Y, 1.0), 1.0));

    /** p(x, y) = x·y */
    private static final MultivariatePolynomial XY = polynomial("p", List.of(X, Y), new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0));

    /** q(x, y) = x + y */
    private static final MultivariatePolynomial X_PLUS_Y = polynomial("q", List.of(X, Y),
            new MultivariatePolynomialTerm(Map.of(X, 1.0), 1.0), new MultivariatePolynomialTerm(Map.of(Y, 1.0), 1.0));

    /** r(x) = √x, whose derivative is infinite at 0 */
    private static final MultivariatePolynomial ROOT_X = polynomial("r", List.of(X), new MultivariatePolynomialTerm(Map.of(X, 0.5), 1.0));

    /** s(u) = sin u */
    private static final TrigonometricFunction SIN_U = TrigonometricFunction.builder().funcName("s").varName("u")
            .trigonometricFunctionType(TrigonometricFunctionType.SINE)
            .innerFunction(new PolynomialFunction(
                    List.of(new PolynomialTerm(1.0, "u", 1)),
                    "i", "u"))
            .build();

    /** sin(x·y) */
    private static final MultivariateFunction SIN_XY = MultivariateFunctions.compose(SIN_U, Map.of(U, XY));

    private static MultivariatePolynomial polynomial(final String name, final List<Variable> variables,
                                                 final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial(name, variables, false, List.of(terms));
    }

    private static void assertMatrix(final double[][] expected, final Matrix actual) {
        assertTrue(Matrix.of(expected).equalsWithin(actual, 1e-12), () -> "expected " + Arrays.deepToString(expected)
                + " but was " + actual);
    }

    @Nested
    class Gradient {

        @Test
        void asFunctions() {
            final List<MultivariateFunction> gradient = MultivariateDerivatives.gradient(X2Y, XY_ORDER);
            assertEquals(2, gradient.size());
            final Map<Variable, Double> point = Map.of(X, 2.0, Y, 3.0);
            assertEquals(12.0, gradient.get(0).evaluate(point), DELTA);
            assertEquals(4.0, gradient.get(1).evaluate(point), DELTA);
            assertThrows(UnsupportedOperationException.class, () -> gradient.add(X2Y));
        }

        @Test
        void atAPoint() {
            assertEquals(RealVector.of(12, 4), MultivariateDerivatives.gradient(X2Y, XY_ORDER, RealVector.of(2, 3)));
        }

        @Test
        void orderOfTheVariablesIsTheOrderOfTheEntries() {
            assertEquals(RealVector.of(4, 12), MultivariateDerivatives.gradient(X2Y, List.of(Y, X), RealVector.of(3, 2)));
        }

        @Test
        void variableTheFunctionDoesNotHaveGivesZero() {
            assertEquals(RealVector.of(12, 4, 0), MultivariateDerivatives.gradient(X2Y, List.of(X, Y, Z), RealVector.of(2, 3, 9)));
        }

        @Test
        void gradientOfAComposition() {
            // ∇ sin(x·y) = (y·cos(x·y), x·cos(x·y))
            final RealVector gradient = MultivariateDerivatives.gradient(SIN_XY, XY_ORDER, RealVector.of(0.5, 2));
            assertTrue(RealVector.of(2 * Math.cos(1), 0.5 * Math.cos(1)).equalsWithin(gradient, DELTA));
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            assertThrows(ArithmeticException.class, () -> MultivariateDerivatives.gradient(ROOT_X, List.of(X), RealVector.of(0)));
        }
    }

    @Nested
    class Jacobian {

        @Test
        void asFunctions() {
            final List<List<MultivariateFunction>> jacobian =
                    MultivariateDerivatives.jacobian(List.of(XY, X_PLUS_Y), XY_ORDER);
            final Map<Variable, Double> point = Map.of(X, 2.0, Y, 3.0);
            assertEquals(3.0, jacobian.get(0).get(0).evaluate(point), DELTA);
            assertEquals(2.0, jacobian.get(0).get(1).evaluate(point), DELTA);
            assertEquals(1.0, jacobian.get(1).get(0).evaluate(point), DELTA);
            assertEquals(1.0, jacobian.get(1).get(1).evaluate(point), DELTA);
            assertThrows(UnsupportedOperationException.class, () -> jacobian.add(List.of()));
            assertThrows(UnsupportedOperationException.class, () -> jacobian.get(0).add(XY));
        }

        @Test
        void atAPointHasARowPerFunctionAndAColumnPerVariable() {
            // (x·y, x + y, sin(x·y)) at (1, 2)
            final Matrix jacobian = MultivariateDerivatives.jacobian(List.of(XY, X_PLUS_Y, SIN_XY), XY_ORDER, RealVector.of(1, 2));
            assertMatrix(new double[][] {{2, 1}, {1, 1}, {2 * Math.cos(2), Math.cos(2)}}, jacobian);
        }

        @Test
        void singleFunctionGivesTheGradientAsARow() {
            assertMatrix(new double[][] {{12, 4}}, MultivariateDerivatives.jacobian(List.of(X2Y), XY_ORDER, RealVector.of(2, 3)));
        }

        @Test
        void noFunctionsIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.jacobian(List.of(), XY_ORDER));
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            assertThrows(ArithmeticException.class,
                    () -> MultivariateDerivatives.jacobian(List.of(XY, ROOT_X), XY_ORDER, RealVector.of(0, 1)));
        }
    }

    @Nested
    class Hessian {

        @Test
        void asFunctions() {
            final List<List<MultivariateFunction>> hessian = MultivariateDerivatives.hessian(X2Y, XY_ORDER);
            final Map<Variable, Double> point = Map.of(X, 2.0, Y, 3.0);
            assertEquals(6.0, hessian.get(0).get(0).evaluate(point), DELTA);
            assertEquals(4.0, hessian.get(0).get(1).evaluate(point), DELTA);
            assertEquals(4.0, hessian.get(1).get(0).evaluate(point), DELTA);
            assertEquals(0.0, hessian.get(1).get(1).evaluate(point), DELTA);
            assertThrows(UnsupportedOperationException.class, () -> hessian.get(1).set(0, XY));
        }

        @Test
        void mixedDerivativeIsSharedAcrossTheDiagonal() {
            final List<List<MultivariateFunction>> hessian = MultivariateDerivatives.hessian(X2Y, XY_ORDER);
            assertSame(hessian.get(0).get(1), hessian.get(1).get(0));
        }

        @Test
        void atAPoint() {
            assertMatrix(new double[][] {{6, 4}, {4, 0}}, MultivariateDerivatives.hessian(X2Y, XY_ORDER, RealVector.of(2, 3)));
        }

        @Test
        void hessianOfAComposition() {
            // sin(x·y): ((-y²·sin, cos - x·y·sin), (cos - x·y·sin, -x²·sin)) at x·y
            final double x = 0.5;
            final double y = 2;
            final double s = Math.sin(x * y);
            final double c = Math.cos(x * y);
            assertMatrix(new double[][] {{-y * y * s, c - x * y * s}, {c - x * y * s, -x * x * s}},
                    MultivariateDerivatives.hessian(SIN_XY, XY_ORDER, RealVector.of(x, y)));
        }

        @Test
        void threeVariables() {
            // x·y·z²: ((0, z², 2yz), (z², 0, 2xz), (2yz, 2xz, 2xy)) at (1, 2, 3)
            final MultivariatePolynomial f = polynomial("g", List.of(X, Y, Z), new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0, Z, 2.0), 1.0));
            assertMatrix(new double[][] {{0, 9, 12}, {9, 0, 6}, {12, 6, 4}},
                    MultivariateDerivatives.hessian(f, List.of(X, Y, Z), RealVector.of(1, 2, 3)));
        }

        @Test
        void secondDerivativeThatIsNotFiniteThrows() {
            assertThrows(ArithmeticException.class, () -> MultivariateDerivatives.hessian(ROOT_X, List.of(X), RealVector.of(0)));
        }
    }

    @Nested
    class DirectionalDerivative {

        @Test
        void gradientDottedWithTheUnitDirection() {
            // ∇(x²·y) at (2, 3) is (12, 4); the unit direction of (3, 4) is (0.6, 0.8)
            assertEquals(10.4, MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.of(3, 4)), DELTA);
        }

        @Test
        void lengthOfTheDirectionDoesNotMatter() {
            final double short_ = MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.of(1, 1));
            final double long_ = MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.of(50, 50));
            assertEquals(16 / Math.sqrt(2), short_, DELTA);
            assertEquals(short_, long_, DELTA);
        }

        @Test
        void alongAnAxisItIsThatPartialDerivative() {
            assertEquals(4.0, MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.of(0, 2)), DELTA);
        }

        @Test
        void zeroDirectionThrows() {
            assertThrows(ArithmeticException.class,
                    () -> MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.zero(2)));
        }

        @Test
        void directionOfTheWrongSizeIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), RealVector.of(1, 2, 3)));
        }

        @Test
        void overflowThrows() {
            final double max = Double.MAX_VALUE;
            final MultivariatePolynomial huge = polynomial("h", List.of(X, Y),
                    new MultivariatePolynomialTerm(Map.of(X, 1.0), max), new MultivariatePolynomialTerm(Map.of(Y, 1.0), max));
            assertThrows(ArithmeticException.class,
                    () -> MultivariateDerivatives.directionalDerivative(huge, XY_ORDER, RealVector.of(0, 0), RealVector.of(1, 1)));
        }

        @Test
        void nullDirectionIsRejected() {
            assertThrows(NullPointerException.class,
                    () -> MultivariateDerivatives.directionalDerivative(X2Y, XY_ORDER, RealVector.of(2, 3), null));
        }
    }

    @Nested
    class InvalidArguments {

        @Test
        void nullsAreRejected() {
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.gradient(null, XY_ORDER));
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.gradient(X2Y, null));
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.gradient(X2Y, Arrays.asList(X, null)));
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.gradient(X2Y, XY_ORDER, null));
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.jacobian(null, XY_ORDER));
            assertThrows(NullPointerException.class, () -> MultivariateDerivatives.jacobian(Arrays.asList(XY, null), XY_ORDER));
        }

        @Test
        void noVariablesIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.gradient(X2Y, List.of()));
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.hessian(X2Y, List.of()));
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.jacobian(List.of(XY), List.of()));
        }

        @Test
        void variableListedTwiceIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.gradient(X2Y, List.of(X, Y, X)));
        }

        @Test
        void pointOfTheWrongSizeIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.gradient(X2Y, XY_ORDER, RealVector.of(1)));
            assertThrows(IllegalArgumentException.class, () -> MultivariateDerivatives.hessian(X2Y, XY_ORDER, RealVector.of(1, 2, 3)));
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateDerivatives.jacobian(List.of(XY), XY_ORDER, RealVector.of(1, 2, 3)));
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        private static final int SIZE = 60;

        /** v0² + v1² + ... plus v0·v1·...·v(SIZE-1) */
        private MultivariatePolynomial bigPolynomial(final List<Variable> variables) {
            final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
            final Map<Variable, Double> product = new java.util.HashMap<>();
            for (final Variable v : variables) {
                terms.add(new MultivariatePolynomialTerm(Map.of(v, 2.0), 1.0));
                product.put(v, 1.0);
            }
            terms.add(new MultivariatePolynomialTerm(product, 1.0));
            return new MultivariatePolynomial("big", variables, false, terms);
        }

        private List<Variable> variables() {
            final List<Variable> variables = new ArrayList<>();
            for (int i = 0; i < SIZE; i++) {
                variables.add(new Variable("v" + i));
            }
            return variables;
        }

        @Test
        void gradientAndHessianOfAPolynomialInManyVariables() {
            final List<Variable> variables = variables();
            final double[] ones = new double[SIZE];
            Arrays.fill(ones, 1.0);
            final MultivariatePolynomial f = bigPolynomial(variables);
            // at (1, ..., 1): ∂f/∂vi = 2 + 1, ∂²f/∂vi² = 2, ∂²f/∂vi∂vj = 1
            final RealVector gradient = MultivariateDerivatives.gradient(f, variables, RealVector.of(ones));
            final Matrix hessian = MultivariateDerivatives.hessian(f, variables, RealVector.of(ones));
            for (int i = 0; i < SIZE; i++) {
                assertEquals(3.0, gradient.get(i), DELTA);
                for (int j = 0; j < SIZE; j++) {
                    assertEquals(i == j ? 2.0 : 1.0, hessian.get(i, j), DELTA);
                }
            }
        }

        @Test
        void jacobianOfManyFunctions() {
            final List<Variable> variables = variables();
            final List<MultivariateFunction> functions = new ArrayList<>();
            for (int i = 0; i < SIZE; i++) {
                // fi = vi · v((i + 1) mod SIZE)
                functions.add(polynomial("f" + i, List.of(variables.get(i), variables.get((i + 1) % SIZE)),
                        new MultivariatePolynomialTerm(Map.of(variables.get(i), 1.0, variables.get((i + 1) % SIZE), 1.0), 1.0)));
            }
            final double[] point = new double[SIZE];
            for (int i = 0; i < SIZE; i++) {
                point[i] = i;
            }
            final Matrix jacobian = MultivariateDerivatives.jacobian(functions, variables, RealVector.of(point));
            for (int i = 0; i < SIZE; i++) {
                final int next = (i + 1) % SIZE;
                for (int j = 0; j < SIZE; j++) {
                    final double expected = j == i ? next : j == next ? i : 0;
                    assertEquals(expected, jacobian.get(i, j), DELTA);
                }
            }
        }
    }
}
