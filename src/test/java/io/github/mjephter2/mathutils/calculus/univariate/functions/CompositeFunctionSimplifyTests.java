package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link CompositeFunction#simplify()}: constants multiplied together, polynomials
 * multiplied together, the constant folded into the polynomial, and other factors kept.
 */
public class CompositeFunctionSimplifyTests {

    private static final double[] POINTS = {-3, -1.5, -0.5, 0.25, 1, 2, 3.5};

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("c", value, false);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("t").varName("x").trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    /** Every factor of a composite, in the order the composite lists them. */
    private static List<UnivariateFunction> factorsOf(final CompositeFunction f) {
        final List<UnivariateFunction> factors = new LinkedList<>();
        factors.addAll(f.getConstantFunctions());
        factors.addAll(f.getPolynomialFactors());
        factors.addAll(f.getRadicalFactors());
        factors.addAll(f.getRationalFunctions());
        factors.addAll(f.getExponentialFunctions());
        factors.addAll(f.getTrigonometricFunctions());
        factors.addAll(f.getOthers());
        return factors;
    }

    /** The factors that are not the constant 1, which every composite may carry. */
    private static List<UnivariateFunction> nonUnitFactorsOf(final CompositeFunction f) {
        return factorsOf(f).stream()
                .filter(factor -> !(factor instanceof ConstantFunction && factor.evaluate(0.0) == 1))
                .toList();
    }

    private static void assertValues(final UnivariateFunction function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), 1e-12, "at x = " + x);
        }
    }

    // ---------- constants and polynomials ----------

    @Nested
    class ConstantsAndPolynomials {

        @Test
        void constantsAndPolynomialsBecomeOnePolynomial() {
            // 3 · 2x · x = 6x²
            final CompositeFunction simplified = product(constant(3), polynomial(2, 0), polynomial(1, 0)).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(PolynomialFunction.class, factors.get(0));
            assertValues(simplified, x -> 6 * x * x);
        }

        @Test
        void polynomialsAreMultiplied() {
            // (x + 1)(x - 1) = x² - 1
            final CompositeFunction simplified = product(polynomial(1, 1), polynomial(1, -1)).simplify();
            assertEquals(1, nonUnitFactorsOf(simplified).size());
            assertValues(simplified, x -> x * x - 1);
        }

        @Test
        void onlyConstantsGiveOneConstant() {
            final CompositeFunction simplified = product(constant(2), constant(5)).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(ConstantFunction.class, factors.get(0));
            assertEquals(10.0, simplified.evaluate(7.0), 0.0);
        }

        @Test
        void constantPolynomialsCountAsConstants() {
            // 2 · (polynomial 3) = 6
            final CompositeFunction simplified = product(constant(2), polynomial(3)).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(ConstantFunction.class, factors.get(0));
            assertEquals(6.0, simplified.evaluate(1.0), 0.0);
        }

        @Test
        void productOfOnesIsOne() {
            assertEquals(1.0, product(constant(1), polynomial(1)).simplify().evaluate(4.0), 0.0);
        }

        @Test
        void factorsThatSimplifyToConstantsAreFoldedIn() {
            // log₁₀(100) · |−3| · x = 6x
            final LogFunction logOfHundred = LogFunction.builder().funcName("l").varName("x").body(constant(100)).base(10).build();
            final AbsoluteValueFunction absOfMinusThree = AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(constant(-3)).build();
            final CompositeFunction simplified = product(logOfHundred, absOfMinusThree, polynomial(1, 0)).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(PolynomialFunction.class, factors.get(0));
            assertValues(simplified, x -> 6 * x);
        }

        @Test
        void zeroTimesAPolynomialIsZero() {
            final CompositeFunction simplified = product(constant(0), polynomial(1, 0)).simplify();
            assertValues(simplified, x -> 0);
        }
    }

    // ---------- other factors ----------

    @Nested
    class OtherFactors {

        @Test
        void constantIsKeptBesideAnotherFactor() {
            final CompositeFunction simplified = product(constant(2), trig(TrigonometricFunctionType.SINE, polynomial(1, 0))).simplify();
            assertEquals(2, nonUnitFactorsOf(simplified).size());
            assertEquals("x", simplified.getVarName());
            assertValues(simplified, x -> 2 * Math.sin(x));
        }

        @Test
        void constantOfOneIsDropped() {
            final CompositeFunction simplified = product(constant(1), trig(TrigonometricFunctionType.SINE, polynomial(1, 0))).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(TrigonometricFunction.class, factors.get(0));
        }

        @Test
        void polynomialAndOtherFactorsAreBothKept() {
            // 3 · x · sin x · cos x = 3x sin x cos x
            final CompositeFunction simplified = product(constant(3), polynomial(1, 0),
                    trig(TrigonometricFunctionType.SINE, polynomial(1, 0)), trig(TrigonometricFunctionType.COSINE, polynomial(1, 0))).simplify();
            assertEquals(3, nonUnitFactorsOf(simplified).size());
            assertValues(simplified, x -> 3 * x * Math.sin(x) * Math.cos(x));
        }

        @Test
        void otherFactorsAreSimplifiedThemselves() {
            // sin(ConstantFunction 0) is the constant 0
            final CompositeFunction simplified = product(trig(TrigonometricFunctionType.COSINE, constant(0)), polynomial(2, 0)).simplify();
            final List<UnivariateFunction> factors = nonUnitFactorsOf(simplified);
            assertEquals(1, factors.size());
            assertInstanceOf(PolynomialFunction.class, factors.get(0));
            assertValues(simplified, x -> 2 * x);
        }

        @Test
        void zeroDoesNotRemoveOtherFactors() {
            // 0 · 1/x stays undefined at 0
            final RationalFunction oneOverX = RationalFunction.builder()
                    .funcName("q").varName("x").numerator(polynomial(1)).denominator(polynomial(1, 0)).build();
            final CompositeFunction simplified = product(constant(0), oneOverX).simplify();
            assertTrue(Double.isNaN(simplified.evaluate(0.0)));
            assertEquals(0.0, simplified.evaluate(2.0), 0.0);
        }
    }

    // ---------- result ----------

    @Nested
    class Result {

        @Test
        void nameIsKept() {
            assertEquals("f", product(constant(3), polynomial(2, 0)).simplify().getFuncName());
        }

        @Test
        void originalIsUnchanged() {
            final CompositeFunction f = product(constant(3), polynomial(2, 0), polynomial(1, 0));
            final int factorsBefore = factorsOf(f).size();
            f.simplify();
            assertEquals(factorsBefore, factorsOf(f).size());
            assertValues(f, x -> 6 * x * x);
        }

        @Test
        void sumOfProductsSimplifiesTermByTerm() {
            // 2 · 3x + x · x
            final ComplexFunction sum = ComplexFunction.builder()
                    .funcName("s").varName("x")
                    .functions(List.of(
                            product(constant(2), polynomial(3, 0)),
                            product(polynomial(1, 0), polynomial(1, 0))))
                    .build();
            final UnivariateFunction simplified = sum.simplify();
            assertInstanceOf(ComplexFunction.class, simplified);
            assertValues(simplified, x -> 6 * x + x * x);
        }
    }
}
