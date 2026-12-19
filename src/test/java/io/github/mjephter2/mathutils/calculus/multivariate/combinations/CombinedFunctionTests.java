package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombinedFunctionTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-12;

    /** p(x, y) = x·y */
    private static final PolynomialFunction XY = new PolynomialFunction("p", List.of(X, Y), false,
            List.of(new PolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0)));

    /** q(x, y) = x + y */
    private static final PolynomialFunction X_PLUS_Y = new PolynomialFunction("q", List.of(X, Y), false,
            List.of(new PolynomialTerm(Map.of(X, 1.0), 1.0), new PolynomialTerm(Map.of(Y, 1.0), 1.0)));

    /** r(z) = z² */
    private static final PolynomialFunction Z_SQUARED = new PolynomialFunction("r", List.of(Z), false,
            List.of(new PolynomialTerm(Map.of(Z, 2.0), 1.0)));

    /** s(x) = sin x, a function of one variable */
    private static final TrigonometricFunction SIN_X = sine("s");

    private static TrigonometricFunction sine(final String name) {
        return TrigonometricFunction.builder().funcName(name).varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                        List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, "x", 1)),
                        "u", "x"))
                .build();
    }

    private static Map<Variable, Double> at(final double x, final double y, final double z) {
        return Map.of(X, x, Y, y, Z, z);
    }

    @Nested
    class Building {

        @Test
        void keepsItsOperationAndBothFunctions() {
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY, XY, SIN_X);
            assertEquals(Operation.MULTIPLY, f.getOperation());
            assertSame(XY, f.getLeft());
            assertSame(SIN_X, f.getRight());
        }

        @Test
        void variablesAreThoseOfBothFunctionsInAlphabeticalOrder() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, Z_SQUARED, XY);
            assertEquals(List.of(X, Y, Z), List.copyOf(f.getVariables()));
        }

        @Test
        void variablesCannotBeChanged() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, XY, SIN_X);
            assertThrows(UnsupportedOperationException.class, () -> f.getVariables().add(Z));
        }

        @Test
        void nullArgumentsAreRejected() {
            assertThrows(NullPointerException.class, () -> new CombinedFunction(null, XY, SIN_X));
            assertThrows(NullPointerException.class, () -> new CombinedFunction(Operation.ADD, null, SIN_X));
            assertThrows(NullPointerException.class, () -> new CombinedFunction(Operation.ADD, XY, null));
        }

        @Test
        void emptyNameIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> new CombinedFunction("", Operation.ADD, XY, SIN_X));
        }

        @Test
        void operationSymbols() {
            assertEquals("+", Operation.ADD.getSymbol());
            assertEquals("-", Operation.SUBTRACT.getSymbol());
            assertEquals("*", Operation.MULTIPLY.getSymbol());
            assertEquals("/", Operation.DIVIDE.getSymbol());
        }
    }

    @Nested
    class Naming {

        @Test
        void givenNameIsKept() {
            assertEquals("h", new CombinedFunction("h", Operation.ADD, XY, SIN_X).getFuncName());
        }

        @Test
        void withoutANameItIsNamedAfterBothFunctions() {
            assertEquals("(p + s)", new CombinedFunction(Operation.ADD, XY, SIN_X).getFuncName());
            assertEquals("(p - s)", new CombinedFunction(Operation.SUBTRACT, XY, SIN_X).getFuncName());
            assertEquals("(p * s)", new CombinedFunction(Operation.MULTIPLY, XY, SIN_X).getFuncName());
            assertEquals("(p / s)", new CombinedFunction(Operation.DIVIDE, XY, SIN_X).getFuncName());
        }

        @Test
        void nestedUnnamedCombinationsAreSpelledOut() {
            final CombinedFunction inner = new CombinedFunction(Operation.ADD, XY, SIN_X);
            assertEquals("((p + s) * r)", new CombinedFunction(Operation.MULTIPLY, inner, Z_SQUARED).getFuncName());
        }

        @Test
        void nestedNamedCombinationsUseTheirName() {
            final CombinedFunction inner = new CombinedFunction("g", Operation.ADD, XY, SIN_X);
            assertEquals("(g * r)", new CombinedFunction(Operation.MULTIPLY, inner, Z_SQUARED).getFuncName());
        }
    }

    @Nested
    class Evaluating {

        @Test
        void eachOperationCombinesTheValues() {
            final Map<Variable, Double> point = at(2, 3, 4);
            assertEquals(6 + 16, new CombinedFunction(Operation.ADD, XY, Z_SQUARED).evaluate(point), DELTA);
            assertEquals(6 - 16, new CombinedFunction(Operation.SUBTRACT, XY, Z_SQUARED).evaluate(point), DELTA);
            assertEquals(6 * 16, new CombinedFunction(Operation.MULTIPLY, XY, Z_SQUARED).evaluate(point), DELTA);
            assertEquals(6.0 / 16, new CombinedFunction(Operation.DIVIDE, XY, Z_SQUARED).evaluate(point), DELTA);
        }

        @Test
        void mixesMultivariateAndUnivariateFunctions() {
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY, XY, SIN_X);
            assertEquals(2 * 3 * Math.sin(2), f.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void valuesForOtherVariablesAreIgnored() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, XY, SIN_X);
            assertEquals(6 + Math.sin(2), f.evaluate(at(2, 3, 100)), DELTA);
        }

        @Test
        void missingValueThrows() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, XY, Z_SQUARED);
            assertThrows(IllegalArgumentException.class, () -> f.evaluate(Map.of(X, 1.0, Y, 1.0)));
        }

        @Test
        void divisionByZeroFollowsDoubleArithmetic() {
            final CombinedFunction f = new CombinedFunction(Operation.DIVIDE, XY, Z_SQUARED);
            assertEquals(Double.POSITIVE_INFINITY, f.evaluate(at(1, 1, 0)));
            assertEquals(Double.NEGATIVE_INFINITY, f.evaluate(at(-1, 1, 0)));
            assertTrue(Double.isNaN(f.evaluate(at(0, 1, 0))));
        }
    }

    @Nested
    class PartialDerivatives {

        @Test
        void sumRule() {
            // d/dx (x·y + sin x) = y + cos x
            final MultivariateFunction d = new CombinedFunction(Operation.ADD, XY, SIN_X).partialDerivative(X);
            assertEquals(3 + Math.cos(2), d.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void differenceRule() {
            // d/dx (x·y - sin x) = y - cos x
            final MultivariateFunction d = new CombinedFunction(Operation.SUBTRACT, XY, SIN_X).partialDerivative(X);
            assertEquals(3 - Math.cos(2), d.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void productRule() {
            // d/dx (x·y · sin x) = y·sin x + x·y·cos x
            final MultivariateFunction d = new CombinedFunction(Operation.MULTIPLY, XY, SIN_X).partialDerivative(X);
            assertEquals(3 * Math.sin(2) + 6 * Math.cos(2), d.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void quotientRule() {
            // d/dx (x·y / sin x) = (y·sin x - x·y·cos x) / sin² x
            final MultivariateFunction d = new CombinedFunction(Operation.DIVIDE, XY, SIN_X).partialDerivative(X);
            final double expected = (3 * Math.sin(2) - 6 * Math.cos(2)) / (Math.sin(2) * Math.sin(2));
            assertEquals(expected, d.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
        }

        @Test
        void variableOfOnlyOneSideTreatsTheOtherAsAConstant() {
            // d/dy (x·y · sin x) = x·sin x
            final MultivariateFunction d = new CombinedFunction(Operation.MULTIPLY, XY, SIN_X).partialDerivative(Y);
            assertEquals(2 * Math.sin(2), d.evaluate(Map.of(X, 2.0, Y, 3.0)), DELTA);
            // d/dz (x·y / z²) = -2·x·y / z³
            final MultivariateFunction dz = new CombinedFunction(Operation.DIVIDE, XY, Z_SQUARED).partialDerivative(Z);
            assertEquals(-2 * 6 / 8.0, dz.evaluate(at(2, 3, 2)), DELTA);
        }

        @Test
        void derivativeWithRespectToAnAbsentVariableIsTheConstantZero() {
            final MultivariateFunction d = new CombinedFunction(Operation.MULTIPLY, XY, SIN_X).partialDerivative(Z);
            assertTrue(d.getVariables().isEmpty());
            assertEquals(0.0, d.evaluate(Map.of()));
        }

        @Test
        void secondDerivativesAgreeInEitherOrder() {
            final CombinedFunction f = new CombinedFunction(Operation.DIVIDE, XY, SIN_X);
            final Map<Variable, Double> point = Map.of(X, 1.3, Y, -0.7);
            final double dxdy = f.partialDerivative(X).partialDerivative(Y).evaluate(point);
            final double dydx = f.partialDerivative(Y).partialDerivative(X).evaluate(point);
            // d²/dxdy (x·y / sin x) = (sin x - x·cos x) / sin² x
            final double expected = (Math.sin(1.3) - 1.3 * Math.cos(1.3)) / (Math.sin(1.3) * Math.sin(1.3));
            assertEquals(expected, dxdy, DELTA);
            assertEquals(expected, dydx, DELTA);
        }
    }

    @Nested
    class Range {

        @Test
        void combinationOfConstantsIsItsSingleValue() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD,
                    MultivariateFunctions.constant(2), MultivariateFunctions.constant(3));
            assertEquals(RealSet.ofValues(5), f.getRange());
        }

        @Test
        void combinationWithVariablesThrows() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, XY, SIN_X);
            assertThrows(UnsupportedOperationException.class, f::getRange);
        }
    }

    @Nested
    class Simplifying {

        @Test
        void foldsConstantsAway() {
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY,
                    new CombinedFunction(Operation.ADD, SIN_X, MultivariateFunctions.constant(0)),
                    MultivariateFunctions.constant(1));
            assertEquals(SIN_X, f.simplify().simplify());
        }

        @Test
        void combinationOfConstantsBecomesAConstant() {
            final CombinedFunction f = new CombinedFunction(Operation.DIVIDE,
                    MultivariateFunctions.constant(3), MultivariateFunctions.constant(4));
            final MultivariateFunction simplified = f.simplify();
            assertTrue(simplified.getVariables().isEmpty());
            assertEquals(0.75, simplified.evaluate(Map.of()));
        }

        @Test
        void resultThatIsStillACombinationKeepsTheName() {
            final CombinedFunction f = new CombinedFunction("h", Operation.SUBTRACT,
                    new CombinedFunction(Operation.ADD, SIN_X, MultivariateFunctions.constant(0)), Z_SQUARED);
            final CombinedFunction simplified = assertInstanceOf(CombinedFunction.class, f.simplify());
            assertEquals("h", simplified.getFuncName());
            assertEquals(Operation.SUBTRACT, simplified.getOperation());
            assertEquals(SIN_X, simplified.getLeft());
            assertEquals(Math.sin(1) - 16, simplified.evaluate(at(1, 0, 4)), DELTA);
        }

        @Test
        void simplifyingLeavesTheFunctionUnchanged() {
            final CombinedFunction inner = new CombinedFunction(Operation.ADD, SIN_X, MultivariateFunctions.constant(0));
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY, inner, XY);
            f.simplify();
            assertSame(inner, f.getLeft());
            assertSame(XY, f.getRight());
        }
    }

    @Nested
    class Equality {

        @Test
        void sameOperationAndFunctionsAreEqualWhateverTheName() {
            final CombinedFunction a = new CombinedFunction("a", Operation.ADD, XY, SIN_X);
            final CombinedFunction b = new CombinedFunction("b", Operation.ADD, XY, sine("t"));
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertEquals(a, a);
        }

        @Test
        void differentOperationOrFunctionsAreNotEqual() {
            final CombinedFunction a = new CombinedFunction(Operation.ADD, XY, SIN_X);
            assertNotEquals(a, new CombinedFunction(Operation.SUBTRACT, XY, SIN_X));
            assertNotEquals(a, new CombinedFunction(Operation.ADD, X_PLUS_Y, SIN_X));
            assertNotEquals(a, new CombinedFunction(Operation.ADD, XY, Z_SQUARED));
            assertNotEquals(a, XY);
            assertFalse(a.equals(null));
        }
    }

    @Nested
    class Printing {

        @Test
        void showsNameVariablesAndFormula() {
            final CombinedFunction f = new CombinedFunction("h", Operation.ADD, XY, SIN_X);
            assertEquals("h(x, y) = x^1.0 * y^1.0 + sin(x)", f.toString());
            assertEquals("x^1.0 * y^1.0 + sin(x)", f.formula());
        }

        @Test
        void nestedCombinationsAndSeveralTermPolynomialsAreParenthesized() {
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY,
                    new CombinedFunction(Operation.SUBTRACT, SIN_X, MultivariateFunctions.constant(2)), X_PLUS_Y);
            assertEquals("((s - 2) * q)", f.getFuncName());
            assertEquals("((s - 2) * q)(x, y) = (sin(x) - 2) * (x^1.0 + y^1.0)", f.toString());
        }

        @Test
        void functionWithADifferenceOfTermsIsParenthesized() {
            // u(x) = x - 1, a polynomial of one variable whose formula has " - " and no " + "
            final io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction xMinusOne =
                    new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                            List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, "x", 1),
                                    new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(-1.0, "x", 0)),
                            "u", "x");
            final String body = xMinusOne.printBody();
            assertTrue(body.contains(" - ") && !body.contains(" + "));
            assertEquals("(" + body + ") * x^1.0 * y^1.0", new CombinedFunction(Operation.MULTIPLY, xMinusOne, XY).formula());
        }

        @Test
        void combinationOnTheRightIsParenthesized() {
            final CombinedFunction f = new CombinedFunction(Operation.SUBTRACT, SIN_X,
                    new CombinedFunction(Operation.MULTIPLY, XY, Z_SQUARED));
            assertEquals("(s - (p * r))", f.getFuncName());
            assertEquals("sin(x) - (x^1.0 * y^1.0 * z^2.0)", f.formula());
        }

        @Test
        void functionWithoutVariables() {
            final CombinedFunction f = new CombinedFunction("c", Operation.DIVIDE,
                    MultivariateFunctions.constant(1), MultivariateFunctions.constant(4));
            assertEquals("c() = 1 / 4", f.toString());
        }
    }

    @Nested
    @Timeout(10)
    class LargeCombinations {

        private MultivariateFunction alternatingSum(final int count) {
            MultivariateFunction sum = XY;
            for (int i = 1; i < count; i++) {
                sum = new CombinedFunction(Operation.ADD, sum, i % 2 == 0 ? XY : SIN_X);
            }
            return sum;
        }

        @Test
        void longChainIsEvaluatedNamedAndPrinted() {
            // x·y + sin x + x·y + ... with 20,000 terms nested on the left
            final int count = 20_000;
            final MultivariateFunction sum = alternatingSum(count);
            final Map<Variable, Double> point = Map.of(X, 0.5, Y, 2.0);
            assertEquals(count / 2 * 1.0 + count / 2 * Math.sin(0.5), sum.evaluate(point), 1e-7);
            assertTrue(sum.getFuncName().startsWith("(".repeat(count - 1) + "p + s) + p) + s)"));
            assertTrue(sum.getFuncName().endsWith(") + s)"));
            assertEquals(count / 2, sum.toString().split("sin\\(x\\)", -1).length - 1);
        }

        @Test
        void derivativeOfALongSum() {
            final int count = 2_000;
            final Map<Variable, Double> point = Map.of(X, 0.5, Y, 2.0);
            // d/dx of the sum: 1000·y + 1000·cos x
            assertEquals(2000 + 1000 * Math.cos(0.5), alternatingSum(count).partialDerivative(X).evaluate(point), 1e-9);
        }

        @Test
        void derivativeOfALongProduct() {
            // (x + y)^200 as a product of 200 factors; d/dx = 200·(x + y)^199
            final int factors = 200;
            MultivariateFunction product = X_PLUS_Y;
            for (int i = 1; i < factors; i++) {
                product = new CombinedFunction(Operation.MULTIPLY, product, X_PLUS_Y);
            }
            final Map<Variable, Double> point = Map.of(X, 0.6, Y, 0.4);
            assertEquals(1.0, product.evaluate(point), 1e-12);
            assertEquals(200.0, product.partialDerivative(X).evaluate(point), 1e-9);
        }
    }
}
