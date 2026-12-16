package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link ExponentialFunction#limit(double)}: base^(limit of the exponent), with the
 * special cases of an exponent going to ±∞, a base of 1, an exponent with no limit, and a base
 * that is not positive.
 */
public class ExponentialLimitTests {

    private static final double DELTA = 1e-9;
    private static final double NUMERIC = 1e-6;
    private static final double INF = Double.POSITIVE_INFINITY;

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

    private static RationalFunction quotient(final Function numerator, final Function denominator) {
        return RationalFunction.builder().funcName("q").varName("x")
                .numerator(numerator).denominator(denominator).build();
    }

    private static ExponentialFunction power(final double base, final Function exponent) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(base).exponent(exponent).build();
    }

    /** 1/x² */
    private static RationalFunction oneOverXSquared() {
        return quotient(polynomial(1), polynomial(1, 0, 0));
    }

    /** -1/x² */
    private static RationalFunction minusOneOverXSquared() {
        return quotient(polynomial(-1), polynomial(1, 0, 0));
    }

    /** 1/x */
    private static RationalFunction oneOverX() {
        return quotient(polynomial(1), polynomial(1, 0));
    }

    @Nested
    class FiniteExponentLimit {

        @Test
        void polynomialExponent() {
            // 2^(x + 1) at 2: 2³ = 8
            assertEquals(8.0, power(2, polynomial(1, 1)).limit(2), DELTA);
        }

        @Test
        void naturalBase() {
            // e^(x²) at 1: e
            assertEquals(Math.E, power(Math.E, polynomial(1, 0, 0)).limit(1), DELTA);
        }

        @Test
        void baseBetweenZeroAndOne() {
            // 0.5^x at 3: 1/8
            assertEquals(0.125, power(0.5, polynomial(1, 0)).limit(3), DELTA);
        }

        @Test
        void exponentWithAHole() {
            // 2^((x² - 1)/(x - 1)) at 1: the exponent tends to 2, so 4
            assertEquals(4.0, power(2, quotient(polynomial(1, 0, -1), polynomial(1, -1))).limit(1), NUMERIC);
        }

        @Test
        void trigonometricExponent() {
            // 3^(sin x) at π/2: 3
            final TrigonometricFunction sine = TrigonometricFunction.builder().funcName("s").varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
            assertEquals(3.0, power(3, sine).limit(Math.PI / 2), DELTA);
        }
    }

    @Nested
    class ExponentGoingToInfinity {

        @Test
        void baseAboveOneToPlusInfinity() {
            // 2^(1/x²) at 0: ∞
            assertEquals(INF, power(2, oneOverXSquared()).limit(0));
        }

        @Test
        void baseAboveOneToMinusInfinity() {
            // 2^(-1/x²) at 0: 0
            assertEquals(0.0, power(2, minusOneOverXSquared()).limit(0), DELTA);
        }

        @Test
        void baseBelowOneToPlusInfinity() {
            // 0.5^(1/x²) at 0: 0
            assertEquals(0.0, power(0.5, oneOverXSquared()).limit(0), DELTA);
        }

        @Test
        void baseBelowOneToMinusInfinity() {
            // 0.5^(-1/x²) at 0: ∞
            assertEquals(INF, power(0.5, minusOneOverXSquared()).limit(0));
        }
    }

    @Nested
    class BaseOne {

        @Test
        void finiteExponent() {
            // 1^(x + 5) at 2: 1
            assertEquals(1.0, power(1, polynomial(1, 5)).limit(2), DELTA);
        }

        @Test
        void exponentGoingToInfinityStillGivesOne() {
            // 1^(1/x²) at 0: 1, not NaN
            assertEquals(1.0, power(1, oneOverXSquared()).limit(0), DELTA);
        }

        @Test
        void exponentWithNoLimitStillGivesOne() {
            // 1^(1/x) at 0: 1/x goes to -∞ and +∞, but 1^(1/x) = 1 on both sides
            assertEquals(1.0, power(1, oneOverX()).limit(0), NUMERIC);
        }
    }

    @Nested
    class NoLimit {

        @Test
        void sidesDiffer() {
            // 2^(1/x) at 0: 0 from the left, ∞ from the right
            assertThrows(ArithmeticException.class, () -> power(2, oneOverX()).limit(0));
        }

        @Test
        void sidesDifferForABaseBelowOne() {
            // 0.5^(1/x) at 0: ∞ from the left, 0 from the right
            assertThrows(ArithmeticException.class, () -> power(0.5, oneOverX()).limit(0));
        }
    }

    @Nested
    class BaseNotPositive {

        @Test
        void negativeBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(-2, polynomial(1, 0)).limit(1));
        }

        @Test
        void zeroBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(0, polynomial(1, 0)).limit(1));
        }

        @Test
        void nanBaseThrows() {
            assertThrows(UnsupportedOperationException.class, () -> power(Double.NaN, polynomial(1, 0)).limit(1));
        }
    }
}
