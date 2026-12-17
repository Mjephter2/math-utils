package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link CompositeFunction#integral()} by parts: a polynomial times an exponential,
 * sine, cosine or log of a linear function, and an exponential times a sine or cosine.
 */
public class CompositeIntegrationByPartsTests {

    /** Largest relative difference allowed between expected and actual values. */
    private static final double ALLOWED_ERROR = 1e-10;

    private static final double[] POINTS = {-2.5, -1, -0.3, 0, 0.4, 1, 1.7, 3};
    private static final double[] POSITIVE_POINTS = {0.1, 0.5, 1, 2, 3.5, 7};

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

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("c", value, false);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder()
                .funcName("t").varName("x").trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static ExponentialFunction exp(final double base, final Function exponent) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(base).exponent(exponent).build();
    }

    private static NaturalLogFunction ln(final Function body) {
        return new NaturalLogFunction("ln", "x", body);
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    private static void assertValues(final Function function, final double[] points, final DoubleUnaryOperator expected) {
        for (final double x : points) {
            final double value = expected.applyAsDouble(x);
            assertEquals(value, function.evaluate(x), ALLOWED_ERROR * Math.max(1, Math.abs(value)), "at x = " + x);
        }
    }

    /** Checks that the derivative of the antiderivative, taken numerically, is the original product. */
    private static void assertDerivativeIsOriginal(final Function original, final double[] points) {
        final Function antiderivative = original.integral();
        final double h = 1e-5;
        for (final double x : points) {
            final double slope = (antiderivative.evaluate(x + h) - antiderivative.evaluate(x - h)) / (2 * h);
            assertEquals(original.evaluate(x), slope, 1e-5 * Math.max(1, Math.abs(original.evaluate(x))), "at x = " + x);
        }
    }

    @Nested
    class PolynomialTimesExponential {

        @Test
        void xTimesEToTheX() {
            // ∫x·eˣ = x·eˣ - eˣ
            assertValues(product(x(), exp(Math.E, x())).integral(), POINTS, x -> (x - 1) * Math.exp(x));
        }

        @Test
        void xSquaredTimesEToTheX() {
            // ∫x²·eˣ = (x² - 2x + 2)·eˣ
            assertValues(product(polynomial(1, 0, 0), exp(Math.E, x())).integral(), POINTS,
                    x -> (x * x - 2 * x + 2) * Math.exp(x));
        }

        @Test
        void linearExponent() {
            // ∫x·e^(2x + 1) = (x/2 - 1/4)·e^(2x + 1)
            assertValues(product(x(), exp(Math.E, polynomial(2, 1))).integral(), POINTS,
                    x -> (x / 2 - 0.25) * Math.exp(2 * x + 1));
        }

        @Test
        void negativeSlope() {
            // ∫x·e^(-x) = -(x + 1)·e^(-x)
            assertValues(product(x(), exp(Math.E, polynomial(-1, 0))).integral(), POINTS, x -> -(x + 1) * Math.exp(-x));
        }

        @Test
        void otherBase() {
            // ∫x·2ˣ = 2ˣ·(x / ln 2 - 1 / ln² 2)
            final double l = Math.log(2);
            assertValues(product(x(), exp(2, x())).integral(), POINTS, x -> Math.pow(2, x) * (x / l - 1 / (l * l)));
        }

        @Test
        void cubicPolynomialWithConstantFactor() {
            // 3·(x³ - x + 2)·e^(x/2)
            assertDerivativeIsOriginal(product(constant(3), polynomial(1, 0, -1, 2), exp(Math.E, polynomial(0.5, 0))), POINTS);
        }

        @Test
        void exponentialFirst() {
            // the order of factors does not matter: ∫eˣ·x = x·eˣ - eˣ
            assertValues(product(exp(Math.E, x()), x()).integral(), POINTS, x -> (x - 1) * Math.exp(x));
        }

        @Test
        void twoPolynomialFactors() {
            // x·(x + 1)·eˣ = (x² + x)·eˣ, ∫ = (x² - x + 1)·eˣ
            assertValues(product(x(), polynomial(1, 1), exp(Math.E, x())).integral(), POINTS,
                    x -> (x * x - x + 1) * Math.exp(x));
        }

        @Test
        void nonPositiveBaseThrows() {
            assertThrows(ArithmeticException.class, () -> product(x(), exp(-2, x())).integral());
        }
    }

    @Nested
    class PolynomialTimesSineOrCosine {

        @Test
        void xTimesSine() {
            // ∫x·sin x = -x·cos x + sin x
            assertValues(product(x(), trig(SINE, x())).integral(), POINTS, x -> -x * Math.cos(x) + Math.sin(x));
        }

        @Test
        void xTimesCosine() {
            // ∫x·cos x = x·sin x + cos x
            assertValues(product(x(), trig(COSINE, x())).integral(), POINTS, x -> x * Math.sin(x) + Math.cos(x));
        }

        @Test
        void xSquaredTimesSine() {
            // ∫x²·sin x = -x²·cos x + 2x·sin x + 2·cos x
            assertValues(product(polynomial(1, 0, 0), trig(SINE, x())).integral(), POINTS,
                    x -> -x * x * Math.cos(x) + 2 * x * Math.sin(x) + 2 * Math.cos(x));
        }

        @Test
        void xSquaredTimesCosine() {
            // ∫x²·cos x = x²·sin x + 2x·cos x - 2·sin x
            assertValues(product(polynomial(1, 0, 0), trig(COSINE, x())).integral(), POINTS,
                    x -> x * x * Math.sin(x) + 2 * x * Math.cos(x) - 2 * Math.sin(x));
        }

        @Test
        void quarticGoesThroughAFullCycle() {
            // x⁴ needs five antiderivatives of sin, more than one cycle of four
            assertDerivativeIsOriginal(product(polynomial(1, 0, 0, 0, 0), trig(SINE, x())), POINTS);
            assertDerivativeIsOriginal(product(polynomial(1, 0, 0, 0, 0), trig(COSINE, x())), POINTS);
        }

        @Test
        void linearInner() {
            // ∫x·sin(2x + 1) = -x·cos(2x + 1)/2 + sin(2x + 1)/4
            assertValues(product(x(), trig(SINE, polynomial(2, 1))).integral(), POINTS,
                    x -> -x * Math.cos(2 * x + 1) / 2 + Math.sin(2 * x + 1) / 4);
        }

        @Test
        void negativeSlopeAndConstant() {
            // -2·(x + 3)·cos(-3x)
            assertDerivativeIsOriginal(product(constant(-2), polynomial(1, 3), trig(COSINE, polynomial(-3, 0))), POINTS);
        }
    }

    @Nested
    class PolynomialTimesLog {

        @Test
        void xTimesLnX() {
            // ∫x·ln x = (x²/2)·ln x - x²/4
            assertValues(product(x(), ln(x())).integral(), POSITIVE_POINTS,
                    x -> x * x / 2 * Math.log(x) - x * x / 4);
        }

        @Test
        void xSquaredTimesLnX() {
            // ∫x²·ln x = (x³/3)·ln x - x³/9
            assertValues(product(polynomial(1, 0, 0), ln(x())).integral(), POSITIVE_POINTS,
                    x -> x * x * x / 3 * Math.log(x) - x * x * x / 9);
        }

        @Test
        void linearBody() {
            // (2x + 1)·ln(3x + 2)
            assertDerivativeIsOriginal(product(polynomial(2, 1), ln(polynomial(3, 2))), POSITIVE_POINTS);
        }

        @Test
        void otherBase() {
            // ∫x·log₂ x = (x²/2)·log₂ x - x² / (4 ln 2)
            final LogFunction log2 = LogFunction.builder().funcName("log").varName("x").base(2).body(x()).build();
            assertValues(product(x(), log2).integral(), POSITIVE_POINTS,
                    x -> x * x / 2 * Math.log(x) / Math.log(2) - x * x / (4 * Math.log(2)));
        }

        @Test
        void withConstantFactor() {
            // 5·x·ln x
            assertValues(product(constant(5), x(), ln(x())).integral(), POSITIVE_POINTS,
                    x -> 5 * (x * x / 2 * Math.log(x) - x * x / 4));
        }

        @Test
        void baseOneThrows() {
            final LogFunction log1 = LogFunction.builder().funcName("log").varName("x").base(1).body(x()).build();
            assertThrows(ArithmeticException.class, () -> product(x(), log1).integral());
        }

        @Test
        void negativeBaseThrows() {
            final LogFunction logNegative = LogFunction.builder().funcName("log").varName("x").base(-2).body(x()).build();
            assertThrows(ArithmeticException.class, () -> product(x(), logNegative).integral());
        }
    }

    @Nested
    class ExponentialTimesSineOrCosine {

        @Test
        void eToTheXTimesSine() {
            // ∫eˣ·sin x = eˣ·(sin x - cos x)/2
            assertValues(product(exp(Math.E, x()), trig(SINE, x())).integral(), POINTS,
                    x -> Math.exp(x) * (Math.sin(x) - Math.cos(x)) / 2);
        }

        @Test
        void eToTheXTimesCosine() {
            // ∫eˣ·cos x = eˣ·(cos x + sin x)/2
            assertValues(product(exp(Math.E, x()), trig(COSINE, x())).integral(), POINTS,
                    x -> Math.exp(x) * (Math.cos(x) + Math.sin(x)) / 2);
        }

        @Test
        void trigFirst() {
            assertValues(product(trig(SINE, x()), exp(Math.E, x())).integral(), POINTS,
                    x -> Math.exp(x) * (Math.sin(x) - Math.cos(x)) / 2);
        }

        @Test
        void linearInnersAndOtherBase() {
            // 3·2^(x - 1)·cos(2x + 0.5)
            assertDerivativeIsOriginal(product(constant(3), exp(2, polynomial(1, -1)), trig(COSINE, polynomial(2, 0.5))), POINTS);
            assertDerivativeIsOriginal(product(exp(Math.E, polynomial(-0.5, 0)), trig(SINE, polynomial(3, 0))), POINTS);
        }

        @Test
        void negativeBaseThrows() {
            assertThrows(ArithmeticException.class, () -> product(exp(-2, x()), trig(SINE, x())).integral());
        }

        @Test
        void tangentIsNotSupported() {
            assertThrows(UnsupportedOperationException.class, () -> product(exp(Math.E, x()), trig(TANGENT, x())).integral());
        }

        @Test
        void nonLinearExponentIsNotSupported() {
            // e^(x²)·sin x
            assertThrows(UnsupportedOperationException.class,
                    () -> product(exp(Math.E, polynomial(1, 0, 0)), trig(SINE, x())).integral());
        }

        @Test
        void twoExponentialsAreNotSupported() {
            assertThrows(UnsupportedOperationException.class,
                    () -> product(exp(Math.E, x()), exp(2, x())).integral());
        }

        @Test
        void constantPolynomialFactorScales() {
            // 4·eˣ·sin x with the 4 as a polynomial of degree 0
            assertValues(product(polynomial(4), exp(Math.E, x()), trig(SINE, x())).integral(), POINTS,
                    x -> 2 * Math.exp(x) * (Math.sin(x) - Math.cos(x)));
        }
    }

    @Nested
    class ConstantInners {

        @Test
        void exponentialOfAConstantIsAConstant() {
            // e² · x · sin x: e² is a constant factor
            assertValues(product(exp(Math.E, polynomial(2)), x(), trig(SINE, x())).integral(), POINTS,
                    x -> Math.exp(2) * (-x * Math.cos(x) + Math.sin(x)));
        }

        @Test
        void sineOfAConstantIsAConstant() {
            // sin(π/2) · x · eˣ = x·eˣ
            assertValues(product(trig(SINE, polynomial(Math.PI / 2)), x(), exp(Math.E, x())).integral(), POINTS,
                    x -> (x - 1) * Math.exp(x));
        }
    }

    @Nested
    class Unsupported {

        @Test
        void polynomialTimesTangentThrows() {
            assertThrows(UnsupportedOperationException.class, () -> product(x(), trig(TANGENT, x())).integral());
        }

        @Test
        void nonLinearInnerThrows() {
            // x·sin(x²) and x·e^(x²) are not handled (they need substitution)
            assertThrows(UnsupportedOperationException.class,
                    () -> product(x(), trig(SINE, polynomial(1, 0, 0))).integral());
            assertThrows(UnsupportedOperationException.class,
                    () -> product(x(), exp(Math.E, polynomial(1, 0, 0))).integral());
        }

        @Test
        void polynomialTimesExponentialTimesSineThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> product(x(), exp(Math.E, x()), trig(SINE, x())).integral());
        }

        @Test
        void sineTimesCosineThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> product(trig(SINE, x()), trig(COSINE, x())).integral());
        }

        @Test
        void polynomialTimesRadicalThrows() {
            assertThrows(UnsupportedOperationException.class,
                    () -> product(x(), new SquareRootFunction("r", "x", polynomial(1, 0, 1))).integral());
        }

        @Test
        void polynomialTimesNonLinearLogThrows() {
            assertThrows(UnsupportedOperationException.class, () -> product(x(), ln(polynomial(1, 0, 1))).integral());
        }
    }
}
