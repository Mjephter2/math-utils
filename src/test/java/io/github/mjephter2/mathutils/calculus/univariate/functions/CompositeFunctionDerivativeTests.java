package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.internal.DerivativeUtils;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * Tests for {@link CompositeFunction#derivative()} (the product rule) and for
 * {@link ComplexFunction#derivative()}, which now flattens the sums it gets from its terms.
 */
public class CompositeFunctionDerivativeTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Sample points away from 0 and from the asymptotes of tan and sec. */
    private static final double[] POINTS = {-2.3, -1.1, -0.4, 0.3, 0.7, 1.2, 2.0, 2.9};

    // ---------- builders ----------

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder()
                .funcName("t")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static ExponentialFunction exp(final UnivariateFunction exponent) {
        return ExponentialFunction.builder()
                .funcName("e")
                .varName("x")
                .base(Math.E)
                .exponent(exponent)
                .build();
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static void assertValues(final UnivariateFunction function, final DoubleUnaryOperator expected) {
        for (final double x : POINTS) {
            assertEquals(expected.applyAsDouble(x), function.evaluate(x), ALLOWED_ERROR, "at x = " + x);
        }
    }

    /** Central difference of f at x, as an independent check of the derivative. */
    private static double centralDifference(final UnivariateFunction f, final double x) {
        final double h = 1e-6;
        return (f.evaluate(x + h) - f.evaluate(x - h)) / (2 * h);
    }

    // ---------- the product rule ----------

    @Nested
    class ProductRule {

        @Test
        void singleFactorIsItsOwnDerivative() {
            // (x³ - 2x)' = 3x² - 2
            assertValues(product(polynomial(1, 0, -2, 0)).derivative(), x -> 3 * x * x - 2);
        }

        @Test
        void twoPolynomials() {
            // (x² · (x + 1))' = 3x² + 2x
            assertValues(product(polynomial(1, 0, 0), polynomial(1, 1)).derivative(), x -> 3 * x * x + 2 * x);
        }

        @Test
        void threePolynomials() {
            // (x · x · x)' = 3x²
            assertValues(product(x(), x(), x()).derivative(), x -> 3 * x * x);
        }

        @Test
        void sineTimesCosine() {
            // (sin x · cos x)' = cos²x - sin²x = cos 2x
            final UnivariateFunction f = product(trig(TrigonometricFunctionType.SINE, x()), trig(TrigonometricFunctionType.COSINE, x()));
            assertValues(f.derivative(), x -> Math.cos(2 * x));
        }

        @Test
        void polynomialTimesExponential() {
            // (x² e^x)' = (x² + 2x) e^x
            final UnivariateFunction f = product(polynomial(1, 0, 0), exp(x()));
            assertValues(f.derivative(), x -> (x * x + 2 * x) * Math.exp(x));
        }

        @Test
        void polynomialTimesSineTimesExponential() {
            // (x sin x e^x)' = sin x e^x + x cos x e^x + x sin x e^x
            final UnivariateFunction f = product(x(), trig(TrigonometricFunctionType.SINE, x()), exp(x()));
            assertValues(f.derivative(),
                    x -> Math.exp(x) * (Math.sin(x) + x * Math.cos(x) + x * Math.sin(x)));
        }

        @Test
        void polynomialTimesAbsoluteValue() {
            // (x · |x|)' = 2|x| away from 0; |x| is kept in the "others" factor list
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(x()).build();
            assertValues(product(x(), abs).derivative(), x -> 2 * Math.abs(x));
        }

        @Test
        void tangentTimesPolynomialOfAnotherInnerFunction() {
            // (tan(2x) · (x + 3))' = 2 sec²(2x) (x + 3) + tan(2x)
            final UnivariateFunction f = product(trig(TrigonometricFunctionType.TANGENT, polynomial(2, 0)), polynomial(1, 3));
            assertValues(f.derivative(), x -> {
                final double sec = 1 / Math.cos(2 * x);
                return 2 * sec * sec * (x + 3) + Math.tan(2 * x);
            });
        }

        @Test
        void nestedCompositeFactor() {
            // ((x · sin x) · e^x)' with the first two factors as their own composite
            final UnivariateFunction inner = product(x(), trig(TrigonometricFunctionType.SINE, x()));
            final UnivariateFunction f = product(inner, exp(x()));
            assertValues(f.derivative(),
                    x -> Math.exp(x) * (Math.sin(x) + x * Math.cos(x) + x * Math.sin(x)));
        }

        @ParameterizedTest
        @ValueSource(doubles = {-2.3, -1.1, -0.4, 0.3, 0.7, 1.2, 2.0, 2.9})
        void matchesCentralDifference(final double x) {
            final UnivariateFunction f = product(polynomial(1, -1, 2), trig(TrigonometricFunctionType.COSINE, polynomial(3, 1)), exp(polynomial(-0.5, 0)));
            assertEquals(centralDifference(f, x), f.derivative().evaluate(x), 1e-5);
        }
    }

    // ---------- constant factors ----------

    @Nested
    class ConstantFactors {

        @Test
        void constantFactorScalesTheDerivative() {
            // (3 · x²)' = 6x
            assertValues(product(constant(3), polynomial(1, 0, 0)).derivative(), x -> 6 * x);
        }

        @Test
        void severalConstantFactorsAreMultiplied() {
            // (2 · x² · -1.5)' = -6x
            assertValues(product(constant(2), polynomial(1, 0, 0), constant(-1.5)).derivative(), x -> -6 * x);
        }

        @Test
        void zeroConstantFactorMakesTheDerivativeZero() {
            assertValues(product(constant(0), polynomial(1, 0, 0)).derivative(), x -> 0);
        }

        @Test
        void constantFactorHasNoTermOfItsOwn() {
            // c · x² has one term, for x², not one for c
            final ComplexFunction derivative = product(constant(3), polynomial(1, 0, 0)).derivative();
            assertEquals(1, derivative.getFunctions().size());
        }

        @ParameterizedTest
        @ValueSource(doubles = {-4, 0, 1, 7.5})
        void onlyConstantFactorsGiveZero(final double value) {
            final ComplexFunction derivative = product(constant(value), constant(2)).derivative();
            assertEquals(1, derivative.getFunctions().size());
            assertValues(derivative, x -> 0);
            assertEquals(0.0, derivative.evaluate(0.0), 0.0);
        }

        @Test
        void constantPolynomialFactorGivesAZeroTerm() {
            // A degree-0 polynomial is not a ConstantFunction, so it gets a term, which is 0
            final UnivariateFunction f = product(PolynomialFunction.constant(5, "k", "x"), polynomial(1, 0, 0));
            assertValues(f.derivative(), x -> 10 * x);
        }
    }

    // ---------- structure ----------

    @Nested
    class Structure {

        @Test
        void oneTermPerNonConstantFactor() {
            final ComplexFunction derivative = product(x(), trig(TrigonometricFunctionType.SINE, x()), exp(x())).derivative();
            assertEquals(3, derivative.getFunctions().size());
        }

        @Test
        void derivativeIsNamedAfterTheFunction() {
            final ComplexFunction derivative = product(x(), x()).derivative();
            assertEquals("f'", derivative.getFuncName());
            assertEquals("x", derivative.getVarName());
            derivative.getFunctions().forEach(term -> assertEquals("f'", term.getFuncName()));
        }

        @Test
        void printsAsASumOfProducts() {
            assertEquals("f'(x) = ( 1 )( 1 )( x ) + ( 1 )( x )( 1 )", product(x(), x()).derivative().printFunc());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final CompositeFunction f = product(polynomial(1, 0, 0), trig(TrigonometricFunctionType.SINE, x()));
            final String before = f.printFunc();
            f.derivative();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> x * x * Math.sin(x));
        }

        @Test
        void compositeBuiltWithTheBuilderWithMissingFactorLists() {
            // Factor lists that were never set are skipped, as in evaluate
            final CompositeFunction f = CompositeFunction.builder()
                    .funcName("f")
                    .varName("x")
                    .polynomialFactors(List.of(polynomial(1, 0, 0), polynomial(1, 1)))
                    .build();
            assertValues(f.derivative(), x -> 3 * x * x + 2 * x);
        }
    }

    // ---------- second derivatives and sums ----------

    @Nested
    class HigherDerivatives {

        @Test
        void secondDerivativeOfAProduct() {
            // (x² e^x)'' = (x² + 4x + 2) e^x
            final UnivariateFunction f = product(polynomial(1, 0, 0), exp(x()));
            assertValues(f.derivative().derivative(), x -> (x * x + 4 * x + 2) * Math.exp(x));
        }

        @Test
        void thirdDerivativeOfSineTimesCosine() {
            // (sin x cos x)''' = (cos 2x)'' = -4 cos 2x
            final UnivariateFunction f = product(trig(TrigonometricFunctionType.SINE, x()), trig(TrigonometricFunctionType.COSINE, x()));
            assertValues(f.derivative().derivative().derivative(), x -> -4 * Math.cos(2 * x));
        }

        @Test
        void secondDerivativeOfSineOfASquare() {
            // sin(x²)' = 2x cos(x²), sin(x²)'' = 2 cos(x²) - 4x² sin(x²)
            final UnivariateFunction f = trig(TrigonometricFunctionType.SINE, polynomial(1, 0, 0));
            assertValues(f.derivative().derivative(), x -> 2 * Math.cos(x * x) - 4 * x * x * Math.sin(x * x));
        }

        @Test
        void secondDerivativeOfTangent() {
            // tan'' = 2 sec² x tan x
            final UnivariateFunction f = trig(TrigonometricFunctionType.TANGENT, x());
            assertValues(f.derivative().derivative(), x -> 2 * Math.tan(x) / (Math.cos(x) * Math.cos(x)));
        }

        @Test
        void complexFunctionDerivativeFlattensTheTermsOfEachProduct() {
            // x·x + x·x·x has derivative 2x + 3x², with 2 + 3 product terms
            final ComplexFunction sum = ComplexFunction.builder()
                    .funcName("s")
                    .varName("x")
                    .functions(List.of(product(x(), x()), product(x(), x(), x())))
                    .build();
            final ComplexFunction derivative = sum.derivative();
            assertEquals(5, derivative.getFunctions().size());
            assertValues(derivative, x -> 2 * x + 3 * x * x);
        }

        @Test
        void secondDerivativeOfTheProductRuleHelper() {
            // (2x³ · 2x²)'' = (4x⁵)'' = 80x³
            final PolynomialFunction f1 = polynomial(2, 0, 0, 0);
            final PolynomialFunction f2 = polynomial(2, 0, 0);
            assertValues(DerivativeUtils.productRule(f1, f2).derivative(), x -> 80 * x * x * x);
        }
    }

    @Test
    void derivativeIsAComplexFunction() {
        assertInstanceOf(ComplexFunction.class, product(x(), x()).derivative());
    }
}
