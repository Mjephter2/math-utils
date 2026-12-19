package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.ComposedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultivariateFunctionsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");

    /** p(x, y) = x·y */
    private static final PolynomialFunction XY = new PolynomialFunction("p", List.of(X, Y), false,
            List.of(new PolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0)));

    /** z(x, y) = 0·x + 0·y, a polynomial whose every coefficient is 0 */
    private static final PolynomialFunction ZERO_POLYNOMIAL = new PolynomialFunction("z", List.of(X, Y), false,
            List.of(new PolynomialTerm(Map.of(X, 1.0), 0.0), new PolynomialTerm(Map.of(Y, 1.0), 0.0)));

    /** s(x) = sin x */
    private static final TrigonometricFunction SIN_X = TrigonometricFunction.builder().funcName("s").varName("x")
            .trigonometricFunctionType(TrigonometricFunctionType.SINE)
            .innerFunction(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                    List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, "x", 1)),
                    "u", "x"))
            .build();

    private static final MultivariateFunction ZERO = MultivariateFunctions.constant(0);
    private static final MultivariateFunction ONE = MultivariateFunctions.constant(1);
    private static final MultivariateFunction TWO = MultivariateFunctions.constant(2);

    private static void assertConstant(final double expected, final MultivariateFunction f) {
        assertTrue(f.getVariables().isEmpty());
        assertEquals(expected, f.evaluate(Map.of()));
    }

    @Nested
    class Constants {

        @Test
        void hasTheValueAndNoVariables() {
            final MultivariateFunction c = MultivariateFunctions.constant(2.5);
            assertConstant(2.5, c);
            assertEquals(RealSet.ofValues(2.5), c.getRange());
        }

        @Test
        void isNamedAfterItsValue() {
            assertEquals("2", TWO.getFuncName());
            assertEquals("-3", MultivariateFunctions.constant(-3).getFuncName());
            assertEquals("0.5", MultivariateFunctions.constant(0.5).getFuncName());
            assertEquals("1.0E20", MultivariateFunctions.constant(1e20).getFuncName());
        }

        @Test
        void negativeZeroIsZero() {
            final MultivariateFunction c = MultivariateFunctions.constant(-0.0);
            assertEquals("0", c.getFuncName());
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(c.evaluate(Map.of())));
        }

        @Test
        void derivativeIsZero() {
            assertConstant(0, TWO.partialDerivative(X));
        }

        @Test
        void notFiniteValuesAreRejected() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateFunctions.constant(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> MultivariateFunctions.constant(Double.POSITIVE_INFINITY));
            assertThrows(IllegalArgumentException.class, () -> MultivariateFunctions.constant(Double.NEGATIVE_INFINITY));
        }
    }

    @Nested
    class FoldingConstants {

        @Test
        void twoConstantsGiveAConstant() {
            assertConstant(5, MultivariateFunctions.sum(TWO, MultivariateFunctions.constant(3)));
            assertConstant(-1, MultivariateFunctions.difference(TWO, MultivariateFunctions.constant(3)));
            assertConstant(6, MultivariateFunctions.product(TWO, MultivariateFunctions.constant(3)));
            assertConstant(0.5, MultivariateFunctions.quotient(ONE, TWO));
        }

        @Test
        void overflowOfTwoConstantsThrows() {
            final MultivariateFunction huge = MultivariateFunctions.constant(Double.MAX_VALUE);
            assertThrows(IllegalArgumentException.class, () -> MultivariateFunctions.product(huge, huge));
        }

        @Test
        void addingZeroGivesTheOtherFunction() {
            assertSame(XY, MultivariateFunctions.sum(ZERO, XY));
            assertSame(XY, MultivariateFunctions.sum(XY, ZERO));
            assertSame(XY, MultivariateFunctions.sum(ZERO_POLYNOMIAL, XY));
            assertSame(SIN_X, MultivariateFunctions.sum(SIN_X, ZERO_POLYNOMIAL));
        }

        @Test
        void subtractingZeroGivesTheFunction() {
            assertSame(XY, MultivariateFunctions.difference(XY, ZERO));
            assertSame(XY, MultivariateFunctions.difference(XY, ZERO_POLYNOMIAL));
        }

        @Test
        void zeroMinusAFunctionIsItsNegative() {
            final CombinedFunction f = assertInstanceOf(CombinedFunction.class, MultivariateFunctions.difference(ZERO, XY));
            assertEquals(Operation.MULTIPLY, f.getOperation());
            assertConstant(-1, f.getLeft());
            assertSame(XY, f.getRight());
            assertEquals(-6, f.evaluate(Map.of(X, 2.0, Y, 3.0)));
        }

        @Test
        void multiplyingByZeroGivesZero() {
            assertConstant(0, MultivariateFunctions.product(ZERO, XY));
            assertConstant(0, MultivariateFunctions.product(XY, ZERO));
            assertConstant(0, MultivariateFunctions.product(SIN_X, ZERO_POLYNOMIAL));
        }

        @Test
        void multiplyingByOneGivesTheFunction() {
            assertSame(XY, MultivariateFunctions.product(ONE, XY));
            assertSame(XY, MultivariateFunctions.product(XY, ONE));
        }

        @Test
        void dividingByOneGivesTheFunction() {
            assertSame(XY, MultivariateFunctions.quotient(XY, ONE));
        }

        @Test
        void dividingByZeroThrows() {
            assertThrows(ArithmeticException.class, () -> MultivariateFunctions.quotient(XY, ZERO));
            assertThrows(ArithmeticException.class, () -> MultivariateFunctions.quotient(TWO, ZERO));
            assertThrows(ArithmeticException.class, () -> MultivariateFunctions.quotient(XY, ZERO_POLYNOMIAL));
        }

        @Test
        void zeroDividedByAFunctionIsKept() {
            // 0 / f is not 0 where f is 0, so it is not folded
            final CombinedFunction f = assertInstanceOf(CombinedFunction.class, MultivariateFunctions.quotient(ZERO, XY));
            assertTrue(Double.isNaN(f.evaluate(Map.of(X, 0.0, Y, 0.0))));
        }
    }

    @Nested
    class Combining {

        @Test
        void otherCombinationsAreKept() {
            for (final Operation operation : Operation.values()) {
                final CombinedFunction f = assertInstanceOf(CombinedFunction.class,
                        MultivariateFunctions.combine(operation, XY, SIN_X));
                assertEquals(operation, f.getOperation());
                assertSame(XY, f.getLeft());
                assertSame(SIN_X, f.getRight());
            }
        }

        @Test
        void constantOtherThanZeroOrOneIsKept() {
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.sum(TWO, XY));
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.difference(XY, TWO));
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.difference(TWO, XY));
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.product(TWO, XY));
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.quotient(XY, TWO));
            assertInstanceOf(CombinedFunction.class, MultivariateFunctions.quotient(ONE, XY));
        }

        @Test
        void eachShortcutUsesItsOperation() {
            assertEquals(Operation.ADD, ((CombinedFunction) MultivariateFunctions.sum(XY, SIN_X)).getOperation());
            assertEquals(Operation.SUBTRACT, ((CombinedFunction) MultivariateFunctions.difference(XY, SIN_X)).getOperation());
            assertEquals(Operation.MULTIPLY, ((CombinedFunction) MultivariateFunctions.product(XY, SIN_X)).getOperation());
            assertEquals(Operation.DIVIDE, ((CombinedFunction) MultivariateFunctions.quotient(XY, SIN_X)).getOperation());
        }

        @Test
        void nullArgumentsAreRejected() {
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.combine(null, XY, SIN_X));
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.sum(null, SIN_X));
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.sum(XY, null));
        }
    }

    @Nested
    class Variables {

        @Test
        void variableFunctionIsTheVariable() {
            final MultivariateFunction x = MultivariateFunctions.variable(X);
            assertEquals("x", x.getFuncName());
            assertEquals(Set.of(X), x.getVariables());
            assertEquals(2.5, x.evaluate(Map.of(X, 2.5)));
            assertEquals(1.0, x.partialDerivative(X).evaluate(Map.of(X, 7.0)));
        }

        @Test
        void nullVariableIsRejected() {
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.variable(null));
        }
    }

    @Nested
    class Composing {

        private final Variable u = new Variable("u");
        private final TrigonometricFunction sinU = TrigonometricFunction.builder().funcName("s").varName("u")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                        List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, "u", 1)),
                        "i", "u"))
                .build();

        @Test
        void replacingAVariableGivesAComposition() {
            final ComposedFunction f = assertInstanceOf(ComposedFunction.class,
                    MultivariateFunctions.compose(sinU, Map.of(u, XY)));
            assertSame(sinU, f.getOuter());
            assertEquals(Map.of(u, XY), f.getSubstitutions());
            assertEquals(Math.sin(6), f.evaluate(Map.of(X, 2.0, Y, 3.0)), 1e-12);
        }

        @Test
        void replacingNoVariableGivesTheOuterFunction() {
            assertSame(sinU, MultivariateFunctions.compose(sinU, Map.of()));
            assertSame(sinU, MultivariateFunctions.compose(sinU, Map.of(X, XY)));
            assertSame(TWO, MultivariateFunctions.compose(TWO, Map.of(u, XY)));
        }

        @Test
        void compositionWithAFunctionOfOneVariable() {
            final ComposedFunction f = assertInstanceOf(ComposedFunction.class, MultivariateFunctions.compose(sinU, XY));
            assertEquals(Map.of(u, XY), f.getSubstitutions());
            assertSame(TWO, MultivariateFunctions.compose(TWO, XY));
        }

        @Test
        void outerFunctionOfSeveralVariablesNeedsTheVariablesNamed() {
            assertThrows(IllegalArgumentException.class, () -> MultivariateFunctions.compose(XY, SIN_X));
        }

        @Test
        void nullArgumentsAreRejected() {
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.compose(null, Map.of(u, XY)));
            assertThrows(NullPointerException.class,
                    () -> MultivariateFunctions.compose(sinU, (Map<Variable, MultivariateFunction>) null));
            final Map<Variable, MultivariateFunction> nullVariable = new java.util.HashMap<>();
            nullVariable.put(null, XY);
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.compose(sinU, nullVariable));
            final Map<Variable, MultivariateFunction> nullFunction = new java.util.HashMap<>();
            nullFunction.put(X, null);
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.compose(sinU, nullFunction));
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.compose(null, XY));
            assertThrows(NullPointerException.class,
                    () -> MultivariateFunctions.compose(sinU, (MultivariateFunction) null));
        }
    }

    @Nested
    class Formulas {

        @Test
        void constantIsItsValue() {
            assertEquals("2", MultivariateFunctions.formula(TWO));
            assertEquals("0.25", MultivariateFunctions.formula(MultivariateFunctions.constant(0.25)));
        }

        @Test
        void polynomialIsItsTerms() {
            assertEquals("x^1.0 * y^1.0", MultivariateFunctions.formula(XY));
        }

        @Test
        void functionOfOneVariableIsItsBody() {
            assertEquals("sin(x)", MultivariateFunctions.formula(SIN_X));
        }

        @Test
        void combinationIsItsFormula() {
            assertEquals("x^1.0 * y^1.0 / sin(x)", MultivariateFunctions.formula(MultivariateFunctions.quotient(XY, SIN_X)));
        }

        @Test
        void anyOtherFunctionIsItsNameAndVariables() {
            final MultivariateFunction g = new MultivariateFunction() {
                @Override
                public String getFuncName() {
                    return "g";
                }

                @Override
                public Set<Variable> getVariables() {
                    return Set.of(Y, X);
                }

                @Override
                public double evaluate(final Map<Variable, Double> values) {
                    return 0;
                }

                @Override
                public MultivariateFunction partialDerivative(final Variable variable) {
                    return ZERO;
                }

                @Override
                public RealSet getRange() {
                    return RealSet.ofValues(0);
                }

                @Override
                public MultivariateFunction simplify() {
                    return this;
                }
            };
            assertEquals("g(x, y)", MultivariateFunctions.formula(g));
            assertEquals("g(x, y)", MultivariateFunctions.formula(MultivariateFunctions.sum(g, g)).split(" \\+ ")[0]);
        }
    }
}
