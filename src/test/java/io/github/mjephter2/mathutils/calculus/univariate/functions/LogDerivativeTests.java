package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedList;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link LogFunction#derivative()}: log_b(g(x))' = g'(x) / (ln(b) · g(x)),
 * for any body g, and for {@link NaturalLogFunction}.
 */
public class LogDerivativeTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Positive sample points, where every body used below is positive. */
    private static final double[] POINTS = {0.2, 0.5, 0.9, 1.3, 2.0, 2.7, 3.5, 5.0};

    // ---------- builders ----------

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "g", "x");
    }

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static LogFunction log(final double base, final UnivariateFunction body) {
        return LogFunction.builder()
                .funcName("f")
                .varName("x")
                .base(base)
                .body(body)
                .build();
    }

    private static NaturalLogFunction ln(final UnivariateFunction body) {
        return new NaturalLogFunction("f", "x", body);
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

    // ---------- bases ----------

    @Nested
    class Bases {

        @Test
        void naturalLogOfX() {
            // ln(x)' = 1 / x
            assertValues(ln(x()).derivative(), x -> 1 / x);
        }

        @Test
        void logBaseEOfXMatchesNaturalLog() {
            assertValues(log(Math.E, x()).derivative(), x -> 1 / x);
        }

        @ParameterizedTest
        @ValueSource(doubles = {2, 10, 0.5, 3.7})
        void logBaseBOfX(final double base) {
            // log_b(x)' = 1 / (x ln b); base 0.5 gives a negative derivative
            assertValues(log(base, x()).derivative(), x -> 1 / (x * Math.log(base)));
        }

        @Test
        void logBase10OfLinearFunction() {
            // log₁₀(3x + 1)' = 3 / ((3x + 1) ln 10)
            assertValues(log(10, polynomial(3, 1)).derivative(), x -> 3 / ((3 * x + 1) * Math.log(10)));
        }
    }

    // ---------- polynomial bodies ----------

    @Nested
    class PolynomialBodies {

        @Test
        void naturalLogOfQuadratic() {
            // ln(2x² + 1)' = 4x / (2x² + 1)
            assertValues(ln(polynomial(2, 0, 1)).derivative(), x -> 4 * x / (2 * x * x + 1));
        }

        @Test
        void naturalLogOfAPowerIsAMultipleOfOneOverX() {
            // ln(x³)' = 3 / x
            assertValues(ln(polynomial(1, 0, 0, 0)).derivative(), x -> 3 / x);
        }

        @Test
        void naturalLogOfAScaledXHasTheSameDerivativeAsLnX() {
            // ln(5x) = ln 5 + ln x, so the derivative is 1 / x
            assertValues(ln(polynomial(5, 0)).derivative(), x -> 1 / x);
        }

        @Test
        void naturalLogOfAConstantPolynomialIsZero() {
            assertValues(ln(PolynomialFunction.constant(7, "k", "x")).derivative(), x -> 0);
        }

        @Test
        void naturalLogOfAConstantFunctionIsZero() {
            final ConstantFunction seven = ConstantFunction.builder().funcName("c").value(7).build();
            assertValues(ln(seven).derivative(), x -> 0);
            assertValues(log(10, seven).derivative(), x -> 0);
        }
    }

    // ---------- other bodies ----------

    @Nested
    class OtherBodies {

        @Test
        void naturalLogOfExponentialIsTheExponentsDerivative() {
            // ln(e^(x²)) = x², so the derivative is 2x
            assertValues(ln(exp(polynomial(1, 0, 0))).derivative(), x -> 2 * x);
        }

        @Test
        void naturalLogOfSineIsCotangent() {
            // ln(sin x)' = cos x / sin x, at points where sin x > 0
            final UnivariateFunction derivative = ln(trig(TrigonometricFunctionType.SINE, x())).derivative();
            for (final double x : new double[] {0.2, 0.9, 1.5, 2.5, 3.0}) {
                assertEquals(Math.cos(x) / Math.sin(x), derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
            }
        }

        @Test
        void naturalLogOfSquareRootIsHalfOfOneOverX() {
            // ln(√x) = ½ ln x, so the derivative is 1 / (2x)
            assertValues(ln(new SquareRootFunction("r", "x", x())).derivative(), x -> 1 / (2 * x));
        }

        @Test
        void naturalLogOfAbsoluteValueIsOneOverXOnBothSides() {
            // ln|x|' = 1 / x, for negative x too
            final UnivariateFunction derivative = ln(AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(x()).build()).derivative();
            for (final double x : new double[] {-3.5, -1.2, -0.4, 0.4, 1.2, 3.5}) {
                assertEquals(1 / x, derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
            }
        }

        @Test
        void naturalLogOfNaturalLog() {
            // ln(ln x)' = 1 / (x ln x), for x > 1
            final UnivariateFunction derivative = ln(ln(x())).derivative();
            for (final double x : new double[] {1.3, 2.0, 2.7, 3.5, 5.0}) {
                assertEquals(1 / (x * Math.log(x)), derivative.evaluate(x), ALLOWED_ERROR, "at x = " + x);
            }
        }

        @Test
        void logBase2OfAQuotient() {
            // log₂(x / (x + 1))' = (1/x - 1/(x + 1)) / ln 2
            final RationalFunction body = RationalFunction.builder()
                    .funcName("q").varName("x").numerator(x()).denominator(polynomial(1, 1)).build();
            assertValues(log(2, body).derivative(), x -> (1 / x - 1 / (x + 1)) / Math.log(2));
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.2, 0.5, 0.9, 1.3, 2.0, 2.7, 3.5, 5.0})
        void matchesCentralDifference(final double x) {
            final UnivariateFunction f = log(3, exp(polynomial(1, 0, 0)));
            assertEquals(centralDifference(f, x), f.derivative().evaluate(x), 1e-5);
        }
    }

    // ---------- outside the domain and higher derivatives ----------

    @Nested
    class EdgeCases {

        @Test
        void derivativeAtABodyZeroIsInfinite() {
            // ln(x)' = 1 / x is infinite at 0, where ln itself is undefined
            assertTrue(Double.isInfinite(ln(x()).derivative().evaluate(0.0)));
        }

        @Test
        void derivativeOutsideTheDomainFollowsTheFormula() {
            // ln(x) is undefined for x < 0, but the formula 1 / x still evaluates there
            assertEquals(-0.5, ln(x()).derivative().evaluate(-2.0), ALLOWED_ERROR);
        }

        @Test
        void secondDerivativeOfNaturalLog() {
            // ln(x)'' = -1 / x²
            assertValues(ln(x()).derivative().derivative(), x -> -1 / (x * x));
        }

        @Test
        void secondDerivativeOfLogOfQuadratic() {
            // ln(x² + 1)'' = (2 - 2x²) / (x² + 1)²
            assertValues(ln(polynomial(1, 0, 1)).derivative().derivative(),
                    x -> (2 - 2 * x * x) / Math.pow(x * x + 1, 2));
        }

        @Test
        void sineOfLogUsesTheLogDerivative() {
            // sin(ln x)' = cos(ln x) / x
            assertValues(trig(TrigonometricFunctionType.SINE, ln(x())).derivative(), x -> Math.cos(Math.log(x)) / x);
        }
    }

    // ---------- structure ----------

    @Nested
    class Structure {

        @Test
        void derivativeIsARationalFunctionNamedAfterTheFunction() {
            final UnivariateFunction derivative = log(10, polynomial(1, 0, 1)).derivative();
            assertInstanceOf(RationalFunction.class, derivative);
            assertEquals("f'", derivative.getFuncName());
            assertEquals("x", derivative.getVarName());
        }

        @Test
        void naturalLogDerivativeIsNamedAfterTheFunction() {
            final UnivariateFunction derivative = ln(x()).derivative();
            assertInstanceOf(RationalFunction.class, derivative);
            assertEquals("f'", derivative.getFuncName());
        }

        @Test
        void originalFunctionIsUnchanged() {
            final LogFunction f = log(2, polynomial(1, 0, 1));
            final String before = f.printFunc();
            f.derivative();
            assertEquals(before, f.printFunc());
            assertValues(f, x -> Math.log(x * x + 1) / Math.log(2));
        }
    }
}
