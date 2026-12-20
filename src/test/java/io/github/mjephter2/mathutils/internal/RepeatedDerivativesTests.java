package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** Tests for {@link RepeatedDerivatives}: small derivatives of polynomial fractions and the common factor they divide out. */
class RepeatedDerivativesTests {

    /** The polynomial in x with the given coefficients, constant term first. */
    private static PolynomialFunction polynomial(final double... coefficients) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int i = coefficients.length - 1; i >= 0; i--) {
            if (coefficients[i] != 0) {
                terms.add(new PolynomialTerm(coefficients[i], "x", i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static RationalFunction fraction(final UnivariateFunction numerator, final UnivariateFunction denominator) {
        return RationalFunction.builder().funcName("f").varName("x").numerator(numerator).denominator(denominator).build();
    }

    /** {@return the central difference (f(x + h) - f(x - h)) / 2h with h = 1e-5} */
    private static double slope(final UnivariateFunction f, final double x) {
        final double h = 1e-5;
        return (f.evaluate(x + h) - f.evaluate(x - h)) / (2 * h);
    }

    private static void assertPolynomialFraction(final UnivariateFunction derivative) {
        final RationalFunction fraction = assertInstanceOf(RationalFunction.class, derivative);
        assertInstanceOf(PolynomialFunction.class, fraction.getDenominator());
    }

    @Test
    void derivativeOfAPolynomialFractionIsAPolynomialFraction() {
        // x / (x² - 1) has derivative -(x² + 1) / (x² - 1)²
        final RationalFunction f = fraction(polynomial(0, 1), polynomial(-1, 0, 1));
        final UnivariateFunction derivative = RepeatedDerivatives.next(f);
        assertPolynomialFraction(derivative);
        for (final double x : new double[]{-3, -0.5, 0, 0.5, 2, 10}) {
            assertEquals(-(x * x + 1) / Math.pow(x * x - 1, 2), derivative.evaluate(x), 1e-12);
        }
    }

    @Test
    void derivativeKeepsEveryRootOfTheDenominatorOutOfTheDomain() {
        // (x - 1)² as the denominator: the common factor x - 1 is divided out once, not twice
        final RationalFunction f = fraction(constant(1), polynomial(1, -2, 1));
        final UnivariateFunction derivative = RepeatedDerivatives.next(f);
        assertPolynomialFraction(derivative);
        assertFalse(derivative.getDomain().contains(1.0));
        assertEquals(-2 / Math.pow(2 - 1, 3), derivative.evaluate(2), 1e-12);
        assertEquals(3, ((PolynomialFunction) ((RationalFunction) derivative).getDenominator()).getDegree());
    }

    @Test
    void derivativeOfZeroOverAPolynomialIsZero() {
        final UnivariateFunction derivative = RepeatedDerivatives.next(fraction(constant(0), polynomial(1, 1)));
        assertEquals(0, derivative.evaluate(3), 0);
        assertFalse(derivative.getDomain().contains(-1.0));
    }

    @Test
    void derivativeOfAProductOfPolynomialsAndConstantsInTheDenominator() {
        // 1 / (2·x·(x + 1))
        final RationalFunction f = fraction(constant(1),
                new CompositeFunction("d", List.of(constant(2), polynomial(0, 1), polynomial(1, 1))));
        final UnivariateFunction derivative = RepeatedDerivatives.next(f);
        assertPolynomialFraction(derivative);
        for (final double x : new double[]{-3, 0.5, 2}) {
            assertEquals(-(2 * x + 1) / (2 * Math.pow(x * (x + 1), 2)), derivative.evaluate(x), 1e-12);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"sqrt(x)", "e^x", "1/(x + 2)", "sin(x)", "ln(x)"})
    void derivativeWithAnotherFactorInTheDenominatorIsTheSimplifiedDerivative(final String other) {
        // 1 / (x · other)
        final UnivariateFunction otherFunction = Functions.parseUnivariate(other);
        final RationalFunction f = fraction(constant(1),
                new CompositeFunction("d", List.of(polynomial(0, 1), otherFunction)));
        final UnivariateFunction derivative = RepeatedDerivatives.next(f);
        assertFalse(derivative instanceof RationalFunction r && r.getDenominator() instanceof PolynomialFunction);
        assertEquals(slope(f, 1.5), derivative.evaluate(1.5), 1e-6);
    }

    @Test
    void derivativeOverAConstantIsTheSimplifiedDerivative() {
        final UnivariateFunction derivative = RepeatedDerivatives.next(fraction(polynomial(0, 0, 1), constant(4)));
        assertEquals(1.5, derivative.evaluate(3), 1e-12);
    }

    @Test
    void derivativeOfARootOverAPolynomialIsTheSimplifiedDerivative() {
        // √x / x
        final RationalFunction f = fraction(Functions.parseUnivariate("sqrt(x)"), polynomial(0, 1));
        assertEquals(slope(f, 2), RepeatedDerivatives.next(f).evaluate(2), 1e-6);
    }

    @Test
    void derivativeOfAFunctionThatIsNotAFractionIsTheSimplifiedDerivative() {
        assertEquals(Math.cos(0.3), RepeatedDerivatives.next(Functions.parseUnivariate("sin(x)")).evaluate(0.3), 1e-12);
    }

    @Test
    void fractionWithNoVariableNameIsWrittenInX() {
        final RationalFunction f = RationalFunction.builder().funcName("f").numerator(constant(1))
                .denominator(polynomial(1, 1)).build();
        assertEquals("x", RepeatedDerivatives.next(f).getVarName());
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void twentiethDerivativeOfOneOverOneMinusXIsSmall() {
        // the k-th derivative of 1/(1 - x) is k!/(1 - x)^(k+1)
        UnivariateFunction derivative = fraction(constant(1), polynomial(1, -1));
        double factorial = 1;
        for (int k = 1; k <= 20; k++) {
            derivative = RepeatedDerivatives.next(derivative);
            factorial *= k;
            assertPolynomialFraction(derivative);
            assertEquals(k + 1, ((PolynomialFunction) ((RationalFunction) derivative).getDenominator()).getDegree());
            assertEquals(factorial / Math.pow(0.5, k + 1), derivative.evaluate(0.5), 1e-9 * factorial * Math.pow(2, k + 1));
        }
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void thirtiethDerivativeOfARationalFunctionWithTwoPoles() {
        // x / (x² - 4) = (1/2)/(x - 2) + (1/2)/(x + 2), so the k-th derivative at 0 is
        // (k!/2)·((-1)^k/(0 - 2)^(k+1) + (-1)^k/(0 + 2)^(k+1))
        UnivariateFunction derivative = fraction(polynomial(0, 1), polynomial(-4, 0, 1));
        double factorial = 1;
        for (int k = 1; k <= 30; k++) {
            derivative = RepeatedDerivatives.next(derivative);
            factorial *= k;
            final double sign = k % 2 == 0 ? 1 : -1;
            final double expected = factorial / 2 * sign * (1 / Math.pow(-2, k + 1) + 1 / Math.pow(2, k + 1));
            assertEquals(expected, derivative.evaluate(0), 1e-9 * Math.max(1, Math.abs(factorial / Math.pow(2, k + 1))));
        }
    }

    @Test
    void commonFactorOfARepeatedRootAndItsDerivative() {
        // gcd((x - 1)², 2(x - 1)) = x - 1
        assertArrayEquals(new double[]{-1, 1}, RepeatedDerivatives.commonFactor(new double[]{1, -2, 1}, new double[]{-2, 2}), 1e-12);
    }

    @Test
    void commonFactorOfCoprimePolynomialsIsOne() {
        // gcd(x² + 1, 2x) = 1
        assertArrayEquals(new double[]{1}, RepeatedDerivatives.commonFactor(new double[]{1, 0, 1}, new double[]{0, 2}));
    }

    @Test
    void commonFactorThatDoesNotDivideBothIsOne() {
        // x² - 1 over 10⁶·(x - 1.0001) leaves 0.0002, small beside 10⁶ but not beside the coefficients of x² - 1
        assertArrayEquals(new double[]{1},
                RepeatedDerivatives.commonFactor(new double[]{-1, 0, 1}, new double[]{-1.0001e6, 1e6}));
    }

    @Test
    void commonFactorOfAFourthPower() {
        // gcd((x + 2)⁴, 4(x + 2)³) = (x + 2)³ = x³ + 6x² + 12x + 8
        assertArrayEquals(new double[]{8, 12, 6, 1},
                RepeatedDerivatives.commonFactor(new double[]{16, 32, 24, 8, 1}, new double[]{32, 48, 24, 4}), 1e-9);
    }
}
