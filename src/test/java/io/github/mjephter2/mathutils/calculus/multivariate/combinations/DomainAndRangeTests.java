package io.github.mjephter2.mathutils.calculus.multivariate.combinations;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DomainAndRangeTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable U = new Variable("u");
    private static final double MAX = Double.MAX_VALUE;
    private static final double HALF_PI = Math.PI / 2;

    private static final MultivariateFunction SIN_X = trig(TrigonometricFunctionType.SINE, "x");
    private static final MultivariateFunction SIN_Y = trig(TrigonometricFunctionType.SINE, "y");
    private static final MultivariateFunction COS_Y = trig(TrigonometricFunctionType.COSINE, "y");
    private static final MultivariateFunction SIN_U = trig(TrigonometricFunctionType.SINE, "u");

    /** x² */
    private static final PolynomialFunction X_SQUARED = polynomial(List.of(X), term(X, 2));
    /** x·y */
    private static final PolynomialFunction XY = polynomial(List.of(X, Y), new PolynomialTerm(Map.of(X, 1.0, Y, 1.0), 1.0));
    /** x + y */
    private static final PolynomialFunction X_PLUS_Y = polynomial(List.of(X, Y), term(X, 1), term(Y, 1));
    /** y² + 1 */
    private static final PolynomialFunction Y_SQUARED_PLUS_ONE = polynomial(List.of(Y), term(Y, 2), new PolynomialTerm(Map.of(), 1.0));
    /** x² + 1 */
    private static final PolynomialFunction X_SQUARED_PLUS_ONE = polynomial(List.of(X), term(X, 2), new PolynomialTerm(Map.of(), 1.0));
    /** √x, defined for x ≥ 0 */
    private static final PolynomialFunction ROOT_X = polynomial(List.of(X), term(X, 0.5));
    /** 1/x, defined for x ≠ 0 */
    private static final PolynomialFunction INVERSE_X = polynomial(List.of(X), term(X, -1));
    /** 1/y, defined for y ≠ 0 */
    private static final PolynomialFunction INVERSE_Y = polynomial(List.of(Y), term(Y, -1));
    /** √x as a function of one variable, whose range [0, ∞) is known */
    private static final Function SQRT_X = new SquareRootFunction("sq", "x", identity("x"));
    /** √u, defined for u ≥ 0 */
    private static final PolynomialFunction ROOT_U = polynomial(List.of(U), term(U, 0.5));
    /** √u / y, defined for u ≥ 0 and y ≠ 0 */
    private static final PolynomialFunction ROOT_U_OVER_Y = polynomial(List.of(U, Y),
            new PolynomialTerm(Map.of(U, 0.5, Y, -1.0), 1.0));
    /** u², a polynomial of one variable */
    private static final io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction U_SQUARED =
            new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                    List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, "u", 2)),
                    "sq", "u");

    private static PolynomialTerm term(final Variable v, final double power) {
        return new PolynomialTerm(Map.of(v, power), 1.0);
    }

    private static PolynomialFunction polynomial(final List<Variable> variables, final PolynomialTerm... terms) {
        return new PolynomialFunction("p", variables, false, List.of(terms));
    }

    private static io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction identity(final String v) {
        return new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                List.of(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(1.0, v, 1)), "i", v);
    }

    private static MultivariateFunction trig(final TrigonometricFunctionType type, final String v) {
        return TrigonometricFunction.builder().funcName("t" + v).varName(v).trigonometricFunctionType(type)
                .innerFunction(identity(v)).build();
    }

    private static Function arctan(final String v) {
        return ArcTangentFunction.builder().funcName("a" + v).varName(v).innerFunction(identity(v)).build();
    }

    private static MultivariateFunction constant(final double value) {
        return MultivariateFunctions.constant(value);
    }

    /** A function of x whose range is the given set and whose domain is unknown. */
    private static MultivariateFunction withRange(final RealSet range) {
        return new MultivariateFunction() {
            @Override
            public String getFuncName() {
                return "w";
            }

            @Override
            public Set<Variable> getVariables() {
                return Set.of(X);
            }

            @Override
            public double evaluate(final Map<Variable, Double> values) {
                return 0;
            }

            @Override
            public MultivariateFunction partialDerivative(final Variable variable) {
                return constant(0);
            }

            @Override
            public RealSet getRange() {
                return range;
            }

            @Override
            public MultivariateFunction simplify() {
                return this;
            }
        };
    }

    @Nested
    class RangeOfACombination {

        @Test
        void functionAndAConstantShiftTheValues() {
            assertEquals(RealSet.of(Range.closed(0, 2)), new CombinedFunction(Operation.ADD, SIN_X, constant(1)).getRange());
            assertEquals(RealSet.of(Range.closed(0, 2)), new CombinedFunction(Operation.ADD, constant(1), SIN_X).getRange());
            assertEquals(RealSet.of(Range.closed(-2, 0)), new CombinedFunction(Operation.SUBTRACT, SIN_X, constant(1)).getRange());
            assertEquals(RealSet.of(Range.closed(2, 4)), new CombinedFunction(Operation.SUBTRACT, constant(3), SIN_X).getRange());
        }

        @Test
        void functionAndAConstantScaleTheValues() {
            assertEquals(RealSet.of(Range.closed(-2, 2)), new CombinedFunction(Operation.MULTIPLY, constant(2), SIN_X).getRange());
            assertEquals(RealSet.of(Range.atMost(0)), new CombinedFunction(Operation.MULTIPLY, X_SQUARED, constant(-3)).getRange());
            assertEquals(RealSet.of(Range.atLeast(0)), new CombinedFunction(Operation.DIVIDE, X_SQUARED, constant(4)).getRange());
            assertEquals(RealSet.of(Range.closed(-2, 2)), new CombinedFunction(Operation.DIVIDE, SIN_X, constant(-0.5)).getRange());
            assertEquals(RealSet.ofValues(0), new CombinedFunction(Operation.MULTIPLY, SIN_X, constant(0)).getRange());
        }

        @Test
        void sumOfFunctionsWithNoVariableInCommon() {
            assertEquals(RealSet.of(Range.atLeast(-1)), new CombinedFunction(Operation.ADD, X_SQUARED, SIN_Y).getRange());
            assertEquals(RealSet.of(Range.open(-Math.PI, Math.PI)),
                    new CombinedFunction(Operation.ADD, arctan("x"), arctan("y")).getRange());
            assertEquals(RealSet.of(Range.open(-HALF_PI - 1, HALF_PI + 1)),
                    new CombinedFunction(Operation.ADD, arctan("x"), SIN_Y).getRange());
        }

        @Test
        void differenceOfFunctionsWithNoVariableInCommon() {
            assertEquals(RealSet.of(Range.closed(-2, 2)), new CombinedFunction(Operation.SUBTRACT, SIN_X, COS_Y).getRange());
            assertEquals(RealSet.of(Range.atLeast(-1)), new CombinedFunction(Operation.SUBTRACT, X_SQUARED, SIN_Y).getRange());
        }

        @Test
        void otherCombinationsThrow() {
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.ADD, X_SQUARED, SIN_X).getRange());
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.SUBTRACT, X_SQUARED, SIN_X).getRange());
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.MULTIPLY, SIN_X, SIN_Y).getRange());
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.DIVIDE, SIN_X, SIN_Y).getRange());
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.DIVIDE, constant(1), SIN_X).getRange());
        }

        @Test
        void partWhoseRangeIsUnknownThrows() {
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.ADD, XY, constant(1)).getRange());
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.MULTIPLY, constant(2), XY).getRange());
        }

        @Test
        void rangeTooLargeForADoubleThrows() {
            final MultivariateFunction hugeSine = new CombinedFunction(Operation.MULTIPLY, constant(MAX), SIN_X);
            final MultivariateFunction hugeCosine = new CombinedFunction(Operation.MULTIPLY, constant(MAX), COS_Y);
            assertThrows(ArithmeticException.class, () -> new CombinedFunction(Operation.ADD, hugeSine, hugeCosine).getRange());
        }
    }

    @Nested
    class DomainOfACombination {

        @Test
        void eachVariableTakesTheValuesAllowedByBothFunctions() {
            final CombinedFunction f = new CombinedFunction(Operation.ADD, ROOT_X, INVERSE_Y);
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0)), Y, RealSet.ofValues(0).complement()), f.getDomain());
        }

        @Test
        void sharedVariableTakesTheValuesInBoth() {
            final CombinedFunction f = new CombinedFunction(Operation.MULTIPLY, ROOT_X, INVERSE_X);
            assertEquals(Map.of(X, RealSet.of(Range.greaterThan(0))), f.getDomain());
        }

        @Test
        void functionsOfOneVariableAndConstantsCount() {
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.all()), new CombinedFunction(Operation.SUBTRACT, SIN_X, COS_Y).getDomain());
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0))), new CombinedFunction(Operation.ADD, constant(2), ROOT_X).getDomain());
        }

        @Test
        void quotientByAFunctionThatIsNeverZero() {
            final CombinedFunction f = new CombinedFunction(Operation.DIVIDE, ROOT_X, Y_SQUARED_PLUS_ONE);
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0)), Y, RealSet.all()), f.getDomain());
        }

        @Test
        void quotientByAFunctionThatCanBeZeroThrows() {
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.DIVIDE, ROOT_X, SIN_Y).getDomain());
        }

        @Test
        void quotientByAFunctionWhoseRangeIsUnknownThrows() {
            assertThrows(UnsupportedOperationException.class, () -> new CombinedFunction(Operation.DIVIDE, SIN_X, XY).getDomain());
        }

        @Test
        void domainCannotBeChanged() {
            final Map<Variable, RealSet> domain = new CombinedFunction(Operation.ADD, ROOT_X, INVERSE_Y).getDomain();
            assertThrows(UnsupportedOperationException.class, () -> domain.put(X, RealSet.all()));
        }
    }

    @Nested
    class RangeOfAComposition {

        @Test
        void innerFunctionCoveringTheOuterDomainGivesTheOuterRange() {
            // sin(x + y): x + y takes every real value
            assertEquals(RealSet.of(Range.closed(-1, 1)), new ComposedFunction(SIN_U, Map.of(U, X_PLUS_Y)).getRange());
        }

        @Test
        void polynomialOverTheInnerRange() {
            // (x + y)², (sin x)² and (x² + 1)²
            assertEquals(RealSet.of(Range.atLeast(0)), new ComposedFunction(U_SQUARED, Map.of(U, X_PLUS_Y)).getRange());
            assertEquals(RealSet.of(Range.closed(0, 1)), new ComposedFunction(U_SQUARED, Map.of(U, SIN_X)).getRange());
            assertEquals(RealSet.of(Range.atLeast(1)), new ComposedFunction(U_SQUARED, Map.of(U, X_SQUARED_PLUS_ONE)).getRange());
        }

        @Test
        void polynomialOverAnInnerRangeOfSeveralIntervals() {
            final MultivariateFunction inner = withRange(RealSet.of(Range.closed(-2, -1), Range.closed(1, 3)));
            assertEquals(RealSet.of(Range.closed(1, 9)), new ComposedFunction(U_SQUARED, Map.of(U, inner)).getRange());
        }

        @Test
        void otherCompositionsThrow() {
            // sin(x²): x² does not cover every real number, and sin is not a polynomial
            assertThrows(UnsupportedOperationException.class, () -> new ComposedFunction(SIN_U, Map.of(U, X_SQUARED)).getRange());
            // √u with u = sin x: the outer function is a multivariate polynomial
            assertThrows(UnsupportedOperationException.class, () -> new ComposedFunction(ROOT_U, Map.of(U, SIN_X)).getRange());
        }

        @Test
        void innerRangeUnknownThrows() {
            assertThrows(UnsupportedOperationException.class, () -> new ComposedFunction(SIN_U, Map.of(U, XY)).getRange());
        }
    }

    @Nested
    class DomainOfAComposition {

        @Test
        void innerFunctionWithValuesInTheOuterDomain() {
            // √(x² + 1)
            assertEquals(Map.of(X, RealSet.all()), new ComposedFunction(ROOT_U, Map.of(U, X_SQUARED_PLUS_ONE)).getDomain());
            // sin(√x)
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0))), new ComposedFunction(SIN_U, Map.of(U, SQRT_X)).getDomain());
        }

        @Test
        void outerVariablesLeftKeepTheirDomain() {
            // √u / y with u = x² + 1
            assertEquals(Map.of(X, RealSet.all(), Y, RealSet.ofValues(0).complement()),
                    new ComposedFunction(ROOT_U_OVER_Y, Map.of(U, X_SQUARED_PLUS_ONE)).getDomain());
        }

        @Test
        void outerVariableLeftAndInnerFunctionShareAVariable() {
            // √u / y with u = y² + 1: y ≠ 0 from the outer function
            assertEquals(Map.of(Y, RealSet.ofValues(0).complement()),
                    new ComposedFunction(ROOT_U_OVER_Y, Map.of(U, Y_SQUARED_PLUS_ONE)).getDomain());
        }

        @Test
        void innerFunctionWithValuesOutsideTheOuterDomainThrows() {
            // √(sin x): sin x can be negative
            assertThrows(UnsupportedOperationException.class, () -> new ComposedFunction(ROOT_U, Map.of(U, SIN_X)).getDomain());
        }

        @Test
        void domainCannotBeChanged() {
            final Map<Variable, RealSet> domain = new ComposedFunction(SIN_U, Map.of(U, SQRT_X)).getDomain();
            assertThrows(UnsupportedOperationException.class, () -> domain.put(X, RealSet.all()));
        }
    }

    @Nested
    class DomainOfAnyFunction {

        @Test
        void constantHasNoVariables() {
            assertEquals(Map.of(), MultivariateFunctions.domain(constant(3)));
        }

        @Test
        void functionOfOneVariableUnderItsVariable() {
            assertEquals(Map.of(X, RealSet.all()), MultivariateFunctions.domain(SIN_X));
        }

        @Test
        void eachKindOfFunction() {
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0))), MultivariateFunctions.domain(ROOT_X));
            assertEquals(Map.of(X, RealSet.of(Range.atLeast(0)), Y, RealSet.ofValues(0).complement()),
                    MultivariateFunctions.domain(new CombinedFunction(Operation.ADD, ROOT_X, INVERSE_Y)));
            assertEquals(Map.of(X, RealSet.all()),
                    MultivariateFunctions.domain(new ComposedFunction(ROOT_U, Map.of(U, X_SQUARED_PLUS_ONE))));
        }

        @Test
        void otherTypeThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> MultivariateFunctions.domain(withRange(RealSet.all())));
        }

        @Test
        void nullIsRejected() {
            assertThrows(NullPointerException.class, () -> MultivariateFunctions.domain(null));
        }

        @Test
        void intersectingDomains() {
            final Map<Variable, RealSet> domain = MultivariateFunctions.intersectDomains(
                    Map.of(X, RealSet.of(Range.atLeast(0)), Y, RealSet.all()),
                    Map.of(X, RealSet.of(Range.atMost(1)), U, RealSet.ofValues(2)));
            assertEquals(Map.of(X, RealSet.of(Range.closed(0, 1)), Y, RealSet.all(), U, RealSet.ofValues(2)), domain);
            assertEquals(List.of(U, X, Y), List.copyOf(domain.keySet()));
            assertThrows(UnsupportedOperationException.class, () -> domain.put(X, RealSet.all()));
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void rangeOfASumOfManyIndependentSines() {
            final int count = 1_000;
            MultivariateFunction sum = trig(TrigonometricFunctionType.SINE, "v0");
            for (int i = 1; i < count; i++) {
                sum = new CombinedFunction(Operation.ADD, sum, trig(TrigonometricFunctionType.SINE, "v" + i));
            }
            assertEquals(RealSet.of(Range.closed(-count, count)), sum.getRange());
            assertEquals(count, ((CombinedFunction) sum).getDomain().size());
        }
    }
}
