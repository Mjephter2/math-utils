package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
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
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link DerivativeUtils#quotientRule} and {@link RationalFunction#derivative()}:
 * (f / g)' = (f'g - fg') / g².
 */
public class QuotientRuleTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Sample points away from 0, ±1, ±2 and the asymptotes of tan. */
    private static final double[] POINTS = {-2.6, -1.4, -0.7, -0.3, 0.4, 0.8, 1.3, 2.4, 3.5};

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

    private static RationalFunction ratio(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder()
                .funcName("R")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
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

    private static AbsoluteValueFunction abs(final UnivariateFunction inner) {
        return AbsoluteValueFunction.builder()
                .funcName("a")
                .varName("x")
                .innerFunction(inner)
                .build();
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

    // ---------- polynomial quotients ----------

    @Nested
    class PolynomialQuotients {

        @Test
        void xOverXPlusOne() {
            // (x / (x + 1))' = 1 / (x + 1)²
            assertValues(ratio(x(), polynomial(1, 1)).derivative(), x -> 1 / ((x + 1) * (x + 1)));
        }

        @Test
        void oneOverX() {
            // (1 / x)' = -1 / x²
            assertValues(ratio(polynomial(1), x()).derivative(), x -> -1 / (x * x));
        }

        @Test
        void constantNumeratorThroughTheHelper() {
            // (3 / (x² + 1))' = -6x / (x² + 1)²
            final PolynomialFunction three = PolynomialFunction.constant(3, "c", "x");
            final PolynomialFunction denominator = polynomial(1, 0, 1);
            assertValues(DerivativeUtils.quotientRule(three, denominator),
                    x -> -6 * x / Math.pow(x * x + 1, 2));
        }

        @Test
        void constantDenominator() {
            // ((x² + 3x) / 4)' = (2x + 3) / 4
            assertValues(ratio(polynomial(1, 3, 0), polynomial(4)).derivative(), x -> (2 * x + 3) / 4);
        }

        @Test
        void quadraticOverLinear() {
            // ((x² - 1) / (x - 2))' = (x² - 4x + 1) / (x - 2)²
            assertValues(ratio(polynomial(1, 0, -1), polynomial(1, -2)).derivative(),
                    x -> (x * x - 4 * x + 1) / Math.pow(x - 2, 2));
        }

        @Test
        void sameNumeratorAndDenominatorGiveZero() {
            // (g / g)' = 0 wherever g ≠ 0
            assertValues(ratio(polynomial(1, 0, -4), polynomial(1, 0, -4)).derivative(), x -> 0);
        }

        @Test
        void quotientThatSimplifiesToAPolynomial() {
            // (x³ / x)' = (x²)' = 2x
            assertValues(ratio(polynomial(1, 0, 0, 0), x()).derivative(), x -> 2 * x);
        }

        @Test
        void derivativeIsNotTheSumFormula() {
            // Guards against the old bug, which computed (f'g + fg') / g²: for x / (x + 1)
            // that is (2x + 1) / (x + 1)², not 1 / (x + 1)²
            final UnivariateFunction derivative = ratio(x(), polynomial(1, 1)).derivative();
            assertEquals(1 / 4.0, derivative.evaluate(1.0), ALLOWED_ERROR);
        }
    }

    // ---------- other functions ----------

    @Nested
    class OtherQuotients {

        @Test
        void sineOverCosineIsSecantSquared() {
            // (sin x / cos x)' = tan' = 1 / cos²x
            final UnivariateFunction f = ratio(trig(TrigonometricFunctionType.SINE, x()), trig(TrigonometricFunctionType.COSINE, x()));
            assertValues(f.derivative(), x -> 1 / (Math.cos(x) * Math.cos(x)));
        }

        @Test
        void exponentialOverX() {
            // (eˣ / x)' = eˣ (x - 1) / x²
            assertValues(ratio(exp(x()), x()).derivative(), x -> Math.exp(x) * (x - 1) / (x * x));
        }

        @Test
        void xOverExponential() {
            // (x / eˣ)' = (1 - x) e⁻ˣ
            assertValues(ratio(x(), exp(x())).derivative(), x -> (1 - x) * Math.exp(-x));
        }

        @Test
        void signOfAPolynomialHasZeroDerivativeAwayFromItsRoots() {
            // g / |g| is ±1, so its derivative is 0 wherever g ≠ 0
            final PolynomialFunction g = polynomial(1, 0, -1);
            assertValues(ratio(g, abs(g)).derivative(), x -> 0);
        }

        @Test
        void secondDerivativeOfAbsoluteValueAwayFromItsCorners() {
            // |x² - 4|'' = 2 sign(x² - 4) away from ±2; it needs the derivative of g / |g|
            final UnivariateFunction second = abs(polynomial(1, 0, -4)).derivative().derivative();
            for (final double x : POINTS) {
                assertEquals(2 * Math.signum(x * x - 4), second.evaluate(x), 1e-6, "at x = " + x);
            }
        }

        @ParameterizedTest
        @ValueSource(doubles = {-2.6, -1.4, -0.7, -0.3, 0.4, 0.8, 1.3, 2.4, 3.5})
        void matchesCentralDifference(final double x) {
            final UnivariateFunction f = ratio(trig(TrigonometricFunctionType.SINE, polynomial(2, 1)), polynomial(1, 0, 3));
            assertEquals(centralDifference(f, x), f.derivative().evaluate(x), 1e-5);
        }
    }

    // ---------- higher derivatives ----------

    @Nested
    class HigherDerivatives {

        @Test
        void secondDerivativeOfOneOverX() {
            // (1 / x)'' = 2 / x³
            assertValues(ratio(polynomial(1), x()).derivative().derivative(), x -> 2 / (x * x * x));
        }

        @Test
        void secondDerivativeOfXOverXPlusOne() {
            // (x / (x + 1))'' = -2 / (x + 1)³
            assertValues(ratio(x(), polynomial(1, 1)).derivative().derivative(), x -> -2 / Math.pow(x + 1, 3));
        }
    }

    // ---------- printed form ----------

    @Test
    void printsTheSubtraction() {
        final UnivariateFunction derivative = ratio(x(), polynomial(1, 1)).derivative();
        assertEquals("(p / p)'(x) = ( 1 )( ( ( 1 )( 1 )( x + 1 ) + ( -1 )( x )( 1 ) ) / ( ( 1 )( x + 1 )( x + 1 ) ) )",
                derivative.printFunc());
    }
}
