package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.LinearSystem.Solution;
import io.github.mjephter2.mathutils.linalg.LinearSystem.SolutionKind;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinearSystemTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-12;

    private static double[] row(final double... entries) {
        return entries;
    }

    private static MultivariatePolynomialTerm term(final double coefficient, final Variable variable) {
        return new MultivariatePolynomialTerm(Map.of(variable, 1.0), coefficient);
    }

    private static MultivariatePolynomialTerm constant(final double value) {
        return new MultivariatePolynomialTerm(Map.of(), value);
    }

    /** The equation p = 0, where p is the sum of the terms, in the variables x, y and z. */
    private static MultivariatePolynomial equation(final MultivariatePolynomialTerm... terms) {
        return equationIn(List.of(), terms);
    }

    private static MultivariatePolynomial equationIn(final List<Variable> variables, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial("E", variables, false, Arrays.asList(terms));
    }

    private static void assertValues(final Solution solution, final double... expected) {
        final List<Double> values = new ArrayList<>(solution.values().values());
        assertEquals(expected.length, values.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], values.get(i), DELTA);
        }
    }

    @Nested
    class FromPolynomials {

        @Test
        void twoEquationsInTwoUnknowns() {
            // 2x + 3y - 5 = 0 and x - y - 1 = 0
            final LinearSystem system = LinearSystem.of(List.of(
                    equation(term(2, X), term(3, Y), constant(-5)),
                    equation(term(1, X), term(-1, Y), constant(-1))));
            assertEquals(List.of(X, Y), system.variables());
            assertEquals(Matrix.of(row(2, 3), row(1, -1)), system.coefficients());
            assertEquals(RealVector.of(5, 1), system.constants());
            final Solution solution = system.solve();
            assertEquals(SolutionKind.UNIQUE, solution.kind());
            assertTrue(solution.exists());
            assertValues(solution, 1.6, 0.6);
            assertEquals(List.of(), solution.freeVariables());
        }

        @Test
        void threeEquationsInThreeUnknowns() {
            // 2x + y - z = 8, -3x - y + 2z = -11, -2x + y + 2z = -3, with terms in any order
            final Solution solution = LinearSystem.of(List.of(
                    equation(constant(-8), term(-1, Z), term(2, X), term(1, Y)),
                    equation(term(2, Z), term(-3, X), term(-1, Y), constant(11)),
                    equation(term(-2, X), term(1, Y), term(2, Z), constant(3)))).solve();
            assertEquals(SolutionKind.UNIQUE, solution.kind());
            assertEquals(2.0, solution.values().get(X), DELTA);
            assertEquals(3.0, solution.values().get(Y), DELTA);
            assertEquals(-1.0, solution.values().get(Z), DELTA);
        }

        @Test
        void unknownsAreSortedByName() {
            final LinearSystem system = LinearSystem.of(List.of(
                    equation(term(1, Z), term(2, X)),
                    equation(term(1, Y), constant(-4))));
            assertEquals(List.of(X, Y, Z), system.variables());
            assertEquals(Matrix.of(row(2, 0, 1), row(0, 1, 0)), system.coefficients());
        }

        @Test
        void likeTermsAreCombined() {
            // x + x - 4 = 0
            final Solution solution = LinearSystem.of(List.of(equation(term(1, X), term(1, X), constant(-4)))).solve();
            assertValues(solution, 2.0);
        }

        @Test
        void termsWithCoefficientZeroAreIgnored() {
            final MultivariatePolynomialTerm zeroSquare = new MultivariatePolynomialTerm(Map.of(X, 2.0), 0.0);
            final Solution solution = LinearSystem.of(List.of(
                    equation(zeroSquare, term(1, X), constant(-1)))).solve();
            assertValues(solution, 1.0);
        }

        @Test
        void declaredButUnusedVariablesAreFreeUnknowns() {
            final Solution solution = LinearSystem.of(List.of(
                    equationIn(List.of(X, Y), term(1, X), constant(-3)))).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, solution.kind());
            assertEquals(List.of(Y), solution.freeVariables());
            assertValues(solution, 3.0, 0.0);
        }

        @Test
        void contradictoryEquationsHaveNoSolution() {
            // x + y = 1 and x + y = 2
            final Solution solution = LinearSystem.of(List.of(
                    equation(term(1, X), term(1, Y), constant(-1)),
                    equation(term(1, X), term(1, Y), constant(-2)))).solve();
            assertEquals(SolutionKind.NONE, solution.kind());
            assertFalse(solution.exists());
            assertEquals(List.of(), solution.freeVariables());
            assertThrows(IllegalStateException.class, solution::values);
        }

        @Test
        void dependentEquationsHaveInfinitelyManySolutions() {
            // x + y = 2 and 2x + 2y = 4
            final Solution solution = LinearSystem.of(List.of(
                    equation(term(1, X), term(1, Y), constant(-2)),
                    equation(term(2, X), term(2, Y), constant(-4)))).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, solution.kind());
            assertTrue(solution.exists());
            assertEquals(List.of(Y), solution.freeVariables());
            assertValues(solution, 2.0, 0.0);
        }

        @Test
        void fewerEquationsThanUnknowns() {
            // x + y + z = 6 and y - z = 0
            final Solution solution = LinearSystem.of(List.of(
                    equation(term(1, X), term(1, Y), term(1, Z), constant(-6)),
                    equation(term(1, Y), term(-1, Z)))).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, solution.kind());
            assertEquals(List.of(Z), solution.freeVariables());
            assertValues(solution, 6.0, 0.0, 0.0);
        }

        @Test
        void moreEquationsThanUnknowns() {
            final MultivariatePolynomial first = equation(term(1, X), term(1, Y), constant(-3));
            final MultivariatePolynomial second = equation(term(1, X), term(-1, Y), constant(-1));
            final Solution consistent = LinearSystem.of(List.of(first, second,
                    equation(term(2, X), term(1, Y), constant(-5)))).solve();
            assertEquals(SolutionKind.UNIQUE, consistent.kind());
            assertValues(consistent, 2.0, 1.0);
            final Solution inconsistent = LinearSystem.of(List.of(first, second,
                    equation(term(2, X), term(1, Y), constant(-6)))).solve();
            assertEquals(SolutionKind.NONE, inconsistent.kind());
        }

        @Test
        void equationsWithoutUnknowns() {
            assertEquals(SolutionKind.NONE,
                    LinearSystem.of(List.of(equationIn(List.of(X), constant(5)))).solve().kind());
            final Solution always = LinearSystem.of(List.of(equationIn(List.of(X), constant(0)))).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, always.kind());
            assertEquals(List.of(X), always.freeVariables());
        }

        @Test
        void needsAtLeastOneEquationAndOneUnknown() {
            assertThrows(IllegalArgumentException.class, () -> LinearSystem.of(List.of()));
            assertThrows(IllegalArgumentException.class, () -> LinearSystem.of(List.of(equation(constant(1)))));
        }

        @Test
        void rejectsEquationsThatAreNotLinear() {
            final MultivariatePolynomialTerm square = new MultivariatePolynomialTerm(Map.of(X, 2.0), 1.0);
            final MultivariatePolynomialTerm product = new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0);
            final MultivariatePolynomialTerm root = new MultivariatePolynomialTerm(Map.of(X, 0.5), 1.0);
            final MultivariatePolynomialTerm reciprocal = new MultivariatePolynomialTerm(Map.of(X, -1.0), 1.0);
            for (final MultivariatePolynomialTerm nonlinear : List.of(square, product, root, reciprocal)) {
                assertThrows(IllegalArgumentException.class,
                        () -> LinearSystem.of(List.of(equation(nonlinear, constant(-1)))));
            }
        }

        @Test
        void exponentZeroCountsAsAConstant() {
            final MultivariatePolynomialTerm xToTheZero = new MultivariatePolynomialTerm(Map.of(X, 0.0), -2.0);
            final Solution solution = LinearSystem.of(List.of(equation(term(1, Y), xToTheZero))).solve();
            assertValues(solution, 2.0);
        }
    }

    @Nested
    class FromAMatrix {

        @Test
        void unknownsAreNamedAfterTheColumns() {
            final LinearSystem system = LinearSystem.of(Matrix.of(row(1, 2, 3)), RealVector.of(6));
            assertEquals(List.of(new Variable("x1"), new Variable("x2"), new Variable("x3")), system.variables());
            assertEquals(Matrix.of(row(1, 2, 3)), system.coefficients());
            assertEquals(RealVector.of(6), system.constants());
        }

        @Test
        void squareSystemWithAUniqueSolution() {
            final Matrix a = Matrix.of(row(2, 1, -1), row(-3, -1, 2), row(-2, 1, 2));
            assertValues(LinearSystem.of(a, RealVector.of(8, -11, -3)).solve(), 2, 3, -1);
        }

        @Test
        void singularSquareSystems() {
            final Matrix a = Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9));
            final Solution some = LinearSystem.of(a, RealVector.of(6, 15, 24)).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, some.kind());
            assertEquals(List.of(new Variable("x3")), some.freeVariables());
            final RealVector x = RealVector.of(some.values().values().stream().mapToDouble(Double::doubleValue).toArray());
            assertTrue(a.multiply(x).equalsWithin(RealVector.of(6, 15, 24), 1e-12));
            assertEquals(SolutionKind.NONE, LinearSystem.of(a, RealVector.of(6, 15, 25)).solve().kind());
        }

        @Test
        void zeroMatrix() {
            final Solution any = LinearSystem.of(Matrix.zero(2, 2), RealVector.zero(2)).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, any.kind());
            assertEquals(2, any.freeVariables().size());
            assertValues(any, 0, 0);
            assertEquals(SolutionKind.NONE, LinearSystem.of(Matrix.zero(2, 2), RealVector.of(0, 1)).solve().kind());
        }

        @Test
        void rightHandSideMustHaveOneEntryPerEquation() {
            assertThrows(IllegalArgumentException.class, () -> LinearSystem.of(Matrix.zero(2, 3), RealVector.zero(3)));
        }

        @Test
        void hugeRightHandSidesAreSolved() {
            assertValues(LinearSystem.of(Matrix.of(row(1, 0), row(0, 2)), RealVector.of(0, 0)).solve(), 0, 0);
            final Solution solution = LinearSystem.of(Matrix.of(row(1, 1), row(1, -1)), RealVector.of(3e20, 1e20)).solve();
            assertEquals(SolutionKind.UNIQUE, solution.kind());
            assertEquals(2e20, solution.values().get(new Variable("x1")), 1e6);
            assertEquals(1e20, solution.values().get(new Variable("x2")), 1e6);
        }

        @Test
        void tinyRightHandSidesStillContradict() {
            final Matrix a = Matrix.of(row(1, 1), row(1, 1));
            assertEquals(SolutionKind.NONE, LinearSystem.of(a, RealVector.of(0, 1e-30)).solve().kind());
            assertEquals(SolutionKind.INFINITELY_MANY, LinearSystem.of(a, RealVector.of(1e-30, 1e-30)).solve().kind());
        }

        @Test
        void roundingNoiseDoesNotMakeASystemContradictory() {
            final Matrix a = Matrix.of(row(0.1, 0.2), row(0.3, 0.6));
            assertEquals(SolutionKind.INFINITELY_MANY, LinearSystem.of(a, RealVector.of(0.3, 0.9)).solve().kind());
        }

        @Test
        void solutionThatOverflowsThrows() {
            final LinearSystem system = LinearSystem.of(Matrix.of(row(1e-300)), RealVector.of(1e300));
            assertThrows(ArithmeticException.class, system::solve);
        }
    }

    @Nested
    class Text {

        @Test
        void systemAsText() {
            final LinearSystem system = LinearSystem.of(List.of(
                    equation(term(2, X), term(-3, Y), constant(-5)),
                    equation(term(1, Y), term(4, Z)),
                    equationIn(List.of(X), constant(1))));
            assertEquals("2.0·x - 3.0·y = 5.0\n1.0·y + 4.0·z = 0.0\n0.0 = -1.0", system.toString());
        }

        @Test
        void solutionAsText() {
            final Solution unique = LinearSystem.of(Matrix.identity(2), RealVector.of(1, 2)).solve();
            assertEquals("UNIQUE {x1=1.0, x2=2.0}", unique.toString());
            final Solution many = LinearSystem.of(Matrix.of(row(1, 1, 1)), RealVector.of(3)).solve();
            assertEquals("INFINITELY_MANY {x1=3.0, x2=0.0, x3=0.0}, free: x2, x3", many.toString());
            assertEquals("NONE", LinearSystem.of(Matrix.zero(1, 1), RealVector.of(1)).solve().toString());
        }

        @Test
        void solutionValuesCannotBeChanged() {
            final Solution solution = LinearSystem.of(Matrix.identity(1), RealVector.of(1)).solve();
            assertThrows(UnsupportedOperationException.class, () -> solution.values().put(X, 2.0));
            assertThrows(UnsupportedOperationException.class, () -> solution.freeVariables().add(X));
        }
    }

    @Nested
    @Timeout(10)
    class LargeSystems {

        @Test
        void threeHundredEquationsBuiltFromPolynomials() {
            final int size = 300;
            final List<Variable> variables = new ArrayList<>();
            for (int j = 0; j < size; j++) {
                variables.add(new Variable(String.format("v%03d", j)));
            }
            // Equation i: size · v_i + Σ_j v_j = 2 · size, whose solution is every v_j = 1.
            final List<MultivariatePolynomial> equations = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
                terms.add(term(size, variables.get(i)));
                for (final Variable variable : variables) {
                    terms.add(term(1, variable));
                }
                terms.add(constant(-2.0 * size));
                equations.add(new MultivariatePolynomial("E", variables, false, terms));
            }
            final Solution solution = LinearSystem.of(equations).solve();
            assertEquals(SolutionKind.UNIQUE, solution.kind());
            for (final double value : solution.values().values()) {
                assertEquals(1.0, value, 1e-9);
            }
        }

        @Test
        void eightHundredByEightHundredSystem() {
            final int size = 800;
            final double[][] entries = new double[size][size];
            final double[] expected = new double[size];
            for (int i = 0; i < size; i++) {
                expected[i] = i % 7 - 3;
                for (int j = 0; j < size; j++) {
                    entries[i][j] = Math.sin(i * 0.5 + j * 0.8) + (i == j ? size : 0);
                }
            }
            final Matrix a = Matrix.of(entries);
            final Solution solution = LinearSystem.of(a, a.multiply(RealVector.of(expected))).solve();
            assertEquals(SolutionKind.UNIQUE, solution.kind());
            final double[] values = solution.values().values().stream().mapToDouble(Double::doubleValue).toArray();
            assertTrue(RealVector.of(values).equalsWithin(RealVector.of(expected), 1e-9));
        }

        @Test
        void wideSystemWithManyFreeVariables() {
            final int equations = 100;
            final int unknowns = 5000;
            final double[][] entries = new double[equations][unknowns];
            for (int i = 0; i < equations; i++) {
                entries[i][i] = 1;
                for (int j = equations; j < unknowns; j++) {
                    entries[i][j] = (i + j) % 3;
                }
            }
            final double[] constants = new double[equations];
            for (int i = 0; i < equations; i++) {
                constants[i] = i % 4;
            }
            final Matrix a = Matrix.of(entries);
            final Solution solution = LinearSystem.of(a, RealVector.of(constants)).solve();
            assertEquals(SolutionKind.INFINITELY_MANY, solution.kind());
            assertEquals(unknowns - equations, solution.freeVariables().size());
            final double[] values = solution.values().values().stream().mapToDouble(Double::doubleValue).toArray();
            assertTrue(a.multiply(RealVector.of(values)).equalsWithin(RealVector.of(constants), 1e-9));
        }
    }
}
