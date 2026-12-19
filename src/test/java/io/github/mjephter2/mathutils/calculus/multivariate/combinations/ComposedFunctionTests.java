package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComposedFunctionTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable U = new Variable("u");
    private static final Variable V = new Variable("v");
    private static final double DELTA = 1e-12;

    /** p(x, y) = x·y */
    private static final MultivariatePolynomial XY = new MultivariatePolynomial("p", List.of(X, Y), false,
            List.of(new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0)));

    /** f(u, v) = u² + v */
    private static final MultivariatePolynomial U2_PLUS_V = new MultivariatePolynomial("f", List.of(U, V), false,
            List.of(new MultivariatePolynomialTerm(Map.of(U, 2.0), 1.0), new MultivariatePolynomialTerm(Map.of(V, 1.0), 1.0)));

    /** g(u, y) = u·y */
    private static final MultivariatePolynomial UY = new MultivariatePolynomial("g", List.of(U, Y), false,
            List.of(new MultivariatePolynomialTerm(Map.of(U, 1.0, Y, 1.0), 1.0)));

    /** q(x) = x² */
    private static final MultivariatePolynomial X_SQUARED = new MultivariatePolynomial("q", List.of(X), false,
            List.of(new MultivariatePolynomialTerm(Map.of(X, 2.0), 1.0)));

    /** s(u) = sin u */
    private static final TrigonometricFunction SIN_U = sine("s", "u");

    /** t(x) = sin x */
    private static final TrigonometricFunction SIN_X = sine("t", "x");

    private static TrigonometricFunction sine(final String name, final String variable) {
        return TrigonometricFunction.builder().funcName(name).varName(variable)
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(new PolynomialFunction(
                        List.of(new PolynomialTerm(1.0, variable, 1)),
                        "i", variable))
                .build();
    }

    /** sin(x·y) */
    private static ComposedFunction sinXY() {
        return new ComposedFunction(SIN_U, Map.of(U, XY));
    }

    @Nested
    class Building {

        @Test
        void keepsTheOuterFunctionAndTheReplacements() {
            final ComposedFunction f = new ComposedFunction(U2_PLUS_V, Map.of(V, XY, U, SIN_X));
            assertSame(U2_PLUS_V, f.getOuter());
            assertEquals(List.of(U, V), List.copyOf(f.getSubstitutions().keySet()));
            assertSame(SIN_X, f.getSubstitutions().get(U));
            assertSame(XY, f.getSubstitutions().get(V));
        }

        @Test
        void replacementsForVariablesTheOuterFunctionDoesNotHaveAreIgnored() {
            final ComposedFunction f = new ComposedFunction(SIN_U, Map.of(U, XY, V, SIN_X));
            assertEquals(Map.of(U, XY), f.getSubstitutions());
        }

        @Test
        void replacementsCannotBeChanged() {
            final Map<Variable, MultivariateFunction> given = new HashMap<>(Map.of(U, XY));
            final ComposedFunction f = new ComposedFunction(SIN_U, given);
            given.put(U, SIN_X);
            assertSame(XY, f.getSubstitutions().get(U));
            assertThrows(UnsupportedOperationException.class, () -> f.getSubstitutions().put(U, SIN_X));
        }

        @Test
        void replacingNoVariableIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new ComposedFunction(SIN_U, Map.of()));
            assertThrows(IllegalArgumentException.class, () -> new ComposedFunction(SIN_U, Map.of(X, XY)));
        }

        @Test
        void nullArgumentsAreRejected() {
            assertThrows(NullPointerException.class, () -> new ComposedFunction(null, Map.of(U, XY)));
            assertThrows(NullPointerException.class, () -> new ComposedFunction(SIN_U, null));
            final Map<Variable, MultivariateFunction> nullVariable = new HashMap<>();
            nullVariable.put(null, XY);
            assertThrows(NullPointerException.class, () -> new ComposedFunction(SIN_U, nullVariable));
            final Map<Variable, MultivariateFunction> nullFunction = new HashMap<>();
            nullFunction.put(U, null);
            assertThrows(NullPointerException.class, () -> new ComposedFunction(SIN_U, nullFunction));
        }

        @Test
        void emptyNameIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new ComposedFunction("", SIN_U, Map.of(U, XY)));
        }

        @Test
        void variablesAreThoseOfTheReplacementsAndTheOuterVariablesLeft() {
            assertEquals(List.of(X, Y), List.copyOf(sinXY().getVariables()));
            // g(u, y) = u·y with u = x²: x from the replacement, y left as it is
            assertEquals(List.of(X, Y), List.copyOf(new ComposedFunction(UY, Map.of(U, X_SQUARED)).getVariables()));
            assertThrows(UnsupportedOperationException.class, () -> sinXY().getVariables().add(U));
        }
    }

    @Nested
    class Naming {

        @Test
        void givenNameIsKept() {
            assertEquals("h", new ComposedFunction("h", SIN_U, Map.of(U, XY)).getFuncName());
        }

        @Test
        void withoutANameItIsTheOuterNameWithWhatGoesInForEachVariable() {
            assertEquals("s(p)", sinXY().getFuncName());
            assertEquals("f(t, p)", new ComposedFunction(U2_PLUS_V, Map.of(U, SIN_X, V, XY)).getFuncName());
            assertEquals("g(q, y)", new ComposedFunction(UY, Map.of(U, X_SQUARED)).getFuncName());
        }
    }

    @Nested
    class Evaluating {

        @Test
        void sineOfAProduct() {
            assertEquals(Math.sin(6), sinXY().evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void severalReplacements() {
            // u² + v with u = sin x and v = x·y
            final ComposedFunction f = new ComposedFunction(U2_PLUS_V, Map.of(U, SIN_X, V, XY));
            assertEquals(Math.sin(2) * Math.sin(2) + 6, f.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void outerVariablesLeftTakeTheirGivenValue() {
            // u·y with u = x²
            final ComposedFunction f = new ComposedFunction(UY, Map.of(U, X_SQUARED));
            assertEquals(4 * 3, f.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void valueGivenForAReplacedVariableIsNotUsed() {
            assertEquals(Math.sin(6), sinXY().evaluate(Map.of(X, 2.0, Y, 3.0, U, 100.0)), DELTA);
        }

        @Test
        void missingValueThrows() {
            final ComposedFunction f = new ComposedFunction(UY, Map.of(U, X_SQUARED));
            assertThrows(IllegalArgumentException.class, () -> f.evaluate(Map.of(X, 2.0)));
            assertThrows(IllegalArgumentException.class, () -> f.evaluate(Map.of(Y, 2.0)));
        }
    }

    @Nested
    class PartialDerivatives {

        @Test
        void chainRuleThroughOneReplacement() {
            // d/dx sin(x·y) = y·cos(x·y), d/dy sin(x·y) = x·cos(x·y)
            final Map<Variable, Double> point = Map.of(X, 0.5, Y, 1.5);
            assertEquals(1.5 * Math.cos(0.75), sinXY().partialDerivative(X).evaluate(point), DELTA);
            assertEquals(0.5 * Math.cos(0.75), sinXY().partialDerivative(Y).evaluate(point), DELTA);
        }

        @Test
        void chainRuleSumsOverEveryReplacement() {
            // u² + v with u = sin x and v = x·y: d/dx = 2·sin x·cos x + y, d/dy = x
            final ComposedFunction f = new ComposedFunction(U2_PLUS_V, Map.of(U, SIN_X, V, XY));
            final Map<Variable, Double> point = Map.of(X, 0.7, Y, -2.0);
            assertEquals(2 * Math.sin(0.7) * Math.cos(0.7) - 2.0, f.partialDerivative(X).evaluate(point), DELTA);
            assertEquals(0.7, f.partialDerivative(Y).evaluate(point), DELTA);
        }

        @Test
        void outerVariableLeftCountsAsItself() {
            // u·y with u = x²: d/dx = 2x·y, d/dy = x²
            final ComposedFunction f = new ComposedFunction(UY, Map.of(U, X_SQUARED));
            final Map<Variable, Double> point = Map.of(X, 3.0, Y, 5.0);
            assertEquals(30.0, f.partialDerivative(X).evaluate(point), DELTA);
            assertEquals(9.0, f.partialDerivative(Y).evaluate(point), DELTA);
        }

        @Test
        void derivativeWithRespectToAnAbsentVariableIsTheConstantZero() {
            final MultivariateFunction d = sinXY().partialDerivative(U);
            assertTrue(d.getVariables().isEmpty());
            assertEquals(0.0, d.evaluate(Map.of()));
        }

        @Test
        void secondDerivativesAgreeInEitherOrder() {
            // d²/dxdy sin(x·y) = cos(x·y) - x·y·sin(x·y)
            final Map<Variable, Double> point = Map.of(X, 0.9, Y, 1.1);
            final double expected = Math.cos(0.99) - 0.99 * Math.sin(0.99);
            assertEquals(expected, sinXY().partialDerivative(X).partialDerivative(Y).evaluate(point), DELTA);
            assertEquals(expected, sinXY().partialDerivative(Y).partialDerivative(X).evaluate(point), DELTA);
        }
    }

    @Nested
    class Range {

        @Test
        void compositionWithoutVariablesIsItsSingleValue() {
            final ComposedFunction f = new ComposedFunction(SIN_U, Map.of(U, MultivariateFunctions.constant(2)));
            assertTrue(f.getVariables().isEmpty());
            assertEquals(RealSet.ofValues(Math.sin(2)), f.getRange());
        }

        @Test
        void compositionWithVariablesThrows() {
            assertThrows(UnsupportedOperationException.class, () -> sinXY().getRange());
        }
    }

    @Nested
    class Simplifying {

        @Test
        void simplifiesTheReplacementsAndKeepsTheName() {
            final ComposedFunction f = new ComposedFunction("h", SIN_U,
                    Map.of(U, new CombinedFunction(Operation.ADD, XY, MultivariateFunctions.constant(0))));
            final ComposedFunction simplified = assertInstanceOf(ComposedFunction.class, f.simplify());
            assertEquals("h", simplified.getFuncName());
            assertSame(XY.getClass(), simplified.getSubstitutions().get(U).getClass());
            assertEquals(Math.sin(6), simplified.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void outerThatSimplifiesToAConstantGivesTheConstant() {
            final MultivariateFunction outer = new CombinedFunction(Operation.MULTIPLY,
                    MultivariateFunctions.variable(U), MultivariateFunctions.constant(0));
            final MultivariateFunction simplified = new ComposedFunction(outer, Map.of(U, XY)).simplify();
            assertTrue(simplified.getVariables().isEmpty());
            assertEquals(0.0, simplified.evaluate(Map.of()));
        }
    }

    @Nested
    class Equality {

        @Test
        void sameOuterAndReplacementsAreEqualWhateverTheName() {
            final ComposedFunction a = new ComposedFunction("a", SIN_U, Map.of(U, XY));
            final ComposedFunction b = new ComposedFunction("b", sine("other", "u"), Map.of(U, XY));
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertEquals(a, a);
        }

        @Test
        void differentOuterOrReplacementsAreNotEqual() {
            final ComposedFunction a = sinXY();
            assertNotEquals(a, new ComposedFunction(SIN_U, Map.of(U, X_SQUARED)));
            assertNotEquals(a, new ComposedFunction(UY, Map.of(U, XY)));
            assertNotEquals(a, XY);
            assertFalse(a.equals(null));
        }
    }

    @Nested
    class Printing {

        @Test
        void showsNameVariablesAndFormula() {
            final ComposedFunction f = new ComposedFunction("h", SIN_U, Map.of(U, XY));
            assertEquals("h(x, y) = sin(u) where u = x^1.0 * y^1.0", f.toString());
            assertEquals("sin(u) where u = x^1.0 * y^1.0", f.formula());
            assertEquals(f.formula(), MultivariateFunctions.formula(f));
        }

        @Test
        void severalReplacementsAreListedInAlphabeticalOrder() {
            final ComposedFunction f = new ComposedFunction(U2_PLUS_V, Map.of(V, XY, U, SIN_X));
            assertEquals("u^2.0 + v^1.0 where u = sin(x), v = x^1.0 * y^1.0", f.formula());
        }

        @Test
        void nestedCompositionsAreParenthesized() {
            final ComposedFunction f = new ComposedFunction(SIN_U, Map.of(U, sinXY()));
            assertEquals("sin(u) where u = (sin(u) where u = x^1.0 * y^1.0)", f.formula());
        }

        @Test
        void compositionInsideACombinationIsParenthesized() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, sinXY(), SIN_X);
            assertEquals("(sin(u) where u = x^1.0 * y^1.0) + sin(x)", f.formula());
        }
    }

    @Nested
    @Timeout(10)
    class LargeCompositions {

        @Test
        void deeplyNestedSines() {
            // sin(sin(...sin(x·y)...)), 300 deep; d/dx is y times the product of cos of each inner value
            final int depth = 300;
            MultivariateFunction f = XY;
            for (int i = 0; i < depth; i++) {
                f = MultivariateFunctions.compose(SIN_U, f);
            }
            final double x = 0.8;
            final double y = 1.2;
            double value = x * y;
            double derivative = y;
            for (int i = 0; i < depth; i++) {
                derivative *= Math.cos(value);
                value = Math.sin(value);
            }
            final Map<Variable, Double> point = Map.of(X, x, Y, y);
            assertEquals(value, f.evaluate(point), DELTA);
            assertEquals(derivative, f.partialDerivative(X).evaluate(point), 1e-10);
        }

        @Test
        void manyReplacedVariables() {
            // v0 + v1 + ... + v499 with every vi replaced by x·y: 500·x·y, d/dx = 500·y
            final int count = 500;
            final List<Variable> variables = new ArrayList<>();
            final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
            final Map<Variable, MultivariateFunction> substitutions = new HashMap<>();
            for (int i = 0; i < count; i++) {
                final Variable v = new Variable("v" + i);
                variables.add(v);
                terms.add(new MultivariatePolynomialTerm(Map.of(v, 1.0), 1.0));
                substitutions.put(v, XY);
            }
            final ComposedFunction f = new ComposedFunction(
                    new MultivariatePolynomial("big", variables, false, terms), substitutions);
            final Map<Variable, Double> point = Map.of(X, 2.0, Y, 3.0);
            assertEquals(3000.0, f.evaluate(point), 1e-9);
            assertEquals(1500.0, f.partialDerivative(X).evaluate(point), 1e-9);
        }
    }
}
