package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericIntegration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.LinkedList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the indefinite and definite integrals of {@link PolynomialFunction}.
 */
public class PolynomialIntegralTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-9;

    /** Builds a polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    /** Returns the coefficient of x^exponent in the polynomial, or 0 if there is no such term. */
    private static double coefficientOf(final PolynomialFunction p, final int exponent) {
        return p.getTerms().stream()
                .filter(t -> t.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    @Nested
    class IndefiniteIntegral {

        @Test
        void constantTermBecomesLinearTerm() {
            // ∫ (3x² - 2x + 5) dx = x³ - x² + 5x
            final PolynomialFunction integral = (PolynomialFunction) polynomial(3, -2, 5).integral();
            assertEquals(1.0, coefficientOf(integral, 3), ALLOWED_ERROR);
            assertEquals(-1.0, coefficientOf(integral, 2), ALLOWED_ERROR);
            assertEquals(5.0, coefficientOf(integral, 1), ALLOWED_ERROR);
            assertEquals(0.0, coefficientOf(integral, 0), ALLOWED_ERROR);
            assertEquals(3, integral.getTerms().size());
        }

        @Test
        void constantOnlyPolynomial() {
            // ∫ 7 dx = 7x
            final PolynomialFunction integral = (PolynomialFunction) polynomial(7).integral();
            assertEquals(1, integral.getTerms().size());
            assertEquals(7.0, coefficientOf(integral, 1), ALLOWED_ERROR);
            assertEquals(1, integral.getDegree());
        }

        @Test
        void printsConstantTermsAntiderivative() {
            final PolynomialFunction integral = (PolynomialFunction) polynomial(3, -2, 5).integral();
            assertEquals("∫p(x)dx = x³ - x² + 5x + C", integral.toString(true));
        }

        @Test
        void degreeGoesUpByOne() {
            assertEquals(1, ((PolynomialFunction) polynomial(4).integral()).getDegree());
            assertEquals(2, ((PolynomialFunction) polynomial(1, 4).integral()).getDegree());
            assertEquals(6, ((PolynomialFunction) polynomial(1, 0, 0, 0, 0, 1).integral()).getDegree());
        }

        @Test
        void isMarkedAsIndefiniteIntegral() {
            final PolynomialFunction p = polynomial(2, 1);
            assertTrue(((PolynomialFunction) p.integral()).isIndefiniteIntegral());
        }

        @Test
        void keepsVariableName() {
            final PolynomialFunction p = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(2.0, "t", 1),
                    new PolynomialTerm(3.0, "t", 0))), "p", "t");
            final PolynomialFunction integral = (PolynomialFunction) p.integral();
            assertEquals("t", integral.getVarName());
            integral.getTerms().forEach(term -> assertEquals("t", term.getVarName()));
        }

        @Test
        void originalPolynomialIsUnchanged() {
            final PolynomialFunction p = polynomial(3, -2, 5);
            p.integral();
            assertEquals(3, p.getTerms().size());
            assertEquals(5.0, coefficientOf(p, 0), ALLOWED_ERROR);
            assertEquals(2, p.getDegree());
        }

        @Test
        void antiderivativeIsZeroAtZero() {
            // No constant of integration is added, so F(0) = 0.
            assertEquals(0.0, polynomial(3, -2, 5).integral().evaluate(0.0), ALLOWED_ERROR);
            assertEquals(0.0, polynomial(-9).integral().evaluate(0.0), ALLOWED_ERROR);
        }

        @ParameterizedTest
        @MethodSource("io.github.mjephter2.mathutils.calculus.univariate.models.functions.PolynomialIntegralTests#samplePolynomials")
        void derivativeOfIntegralIsOriginal(final PolynomialFunction p) {
            final Function roundTrip = p.integral().derivative();
            for (double x = -3; x <= 3; x += 0.5) {
                assertEquals(p.evaluate(x), roundTrip.evaluate(x), ALLOWED_ERROR, "at x = " + x);
            }
        }
    }

    @Nested
    class DefiniteIntegral {

        @Test
        void bugReportExample() {
            // ∫_-2^4 (3x² - 2x + 5) dx = [x³ - x² + 5x] = 68 - (-22) = 90 (used to return 60)
            assertEquals(90.0, polynomial(3, -2, 5).integral(-2, 4), ALLOWED_ERROR);
        }

        @Test
        void constantPolynomialIsWidthTimesValue() {
            assertEquals(15.0, polynomial(5).integral(1, 4), ALLOWED_ERROR);
            assertEquals(-6.0, polynomial(-2).integral(-1, 2), ALLOWED_ERROR);
        }

        @Test
        void resultIsNotRoundedToTwoDecimals() {
            // ∫_0^1 x² dx = 1/3 (used to return 0.33)
            assertEquals(1.0 / 3, polynomial(1, 0, 0).integral(0, 1), 1e-15);
            // ∫_0^1 x^6 dx = 1/7 (used to return 0.14)
            assertEquals(1.0 / 7, polynomial(1, 0, 0, 0, 0, 0, 0).integral(0, 1), 1e-15);
        }

        @Test
        void smallResultsAreNotRoundedToZero() {
            // ∫_0^0.1 x dx = 0.005 (used to return 0.01); ∫_0^0.01 x dx = 0.00005 (used to return 0.0)
            assertEquals(0.005, polynomial(1, 0).integral(0, 0.1), 1e-15);
            assertEquals(0.00005, polynomial(1, 0).integral(0, 0.01), 1e-15);
        }

        @Test
        void equalBoundsGiveZero() {
            assertEquals(0.0, polynomial(3, -2, 5).integral(2.5, 2.5), ALLOWED_ERROR);
        }

        @Test
        void reversedBoundsNegateTheResult() {
            final PolynomialFunction p = polynomial(3, -2, 5);
            assertEquals(-90.0, p.integral(4, -2), ALLOWED_ERROR);
            assertEquals(-p.integral(-2, 4), p.integral(4, -2), ALLOWED_ERROR);
        }

        @Test
        void entirelyNegativeInterval() {
            // ∫_-3^-1 x² dx = (-1 + 27) / 3 = 26/3
            assertEquals(26.0 / 3, polynomial(1, 0, 0).integral(-3, -1), ALLOWED_ERROR);
        }

        @Test
        void oddFunctionOverSymmetricIntervalIsZero() {
            // x³ - 4x is odd
            assertEquals(0.0, polynomial(1, 0, -4, 0).integral(-5, 5), ALLOWED_ERROR);
        }

        @Test
        void evenFunctionOverSymmetricIntervalIsTwiceHalf() {
            final PolynomialFunction even = polynomial(2, 0, 3); // 2x² + 3
            assertEquals(2 * even.integral(0, 3), even.integral(-3, 3), ALLOWED_ERROR);
        }

        @Test
        void areaBelowAxisIsNegative() {
            // ∫_0^2 (x² - 4) dx = 8/3 - 8 = -16/3
            assertEquals(-16.0 / 3, polynomial(1, 0, -4).integral(0, 2), ALLOWED_ERROR);
        }

        @Test
        void intervalsAreAdditive() {
            final PolynomialFunction p = polynomial(1, -3, 2, 7);
            assertEquals(p.integral(-1, 5), p.integral(-1, 2) + p.integral(2, 5), ALLOWED_ERROR);
        }

        @Test
        void integralIsLinear() {
            // ∫(p + q) = ∫p + ∫q, and ∫(k·p) = k·∫p
            final PolynomialFunction p = polynomial(1, 2, 3);
            final PolynomialFunction q = polynomial(4, 0, -1, 5);
            final PolynomialFunction sum = polynomial(4, 1, 1, 8);
            final PolynomialFunction tripled = polynomial(3, 6, 9);
            assertEquals(p.integral(-1, 2) + q.integral(-1, 2), sum.integral(-1, 2), ALLOWED_ERROR);
            assertEquals(3 * p.integral(-1, 2), tripled.integral(-1, 2), ALLOWED_ERROR);
        }

        @Test
        void largeBoundsKeepRelativePrecision() {
            // ∫_0^1000 x² dx = 1e9 / 3
            assertEquals(1e9 / 3, polynomial(1, 0, 0).integral(0, 1000), 1e-4);
        }

        @Test
        void fractionalBounds() {
            // ∫_0.5^1.5 (2x + 1) dx = [x² + x] = 3.75 - 0.75 = 3
            assertEquals(3.0, polynomial(2, 1).integral(0.5, 1.5), ALLOWED_ERROR);
        }

        @ParameterizedTest
        @MethodSource("io.github.mjephter2.mathutils.calculus.univariate.models.functions.PolynomialIntegralTests#samplePolynomials")
        void matchesNumericIntegration(final PolynomialFunction p) {
            final double[][] intervals = {{0, 1}, {-2, 3}, {-4, -1}, {1.5, 2.25}, {3, -1}};
            for (final double[] bounds : intervals) {
                assertEquals(
                        NumericIntegration.integrate(p, bounds[0], bounds[1]),
                        p.integral(bounds[0], bounds[1]),
                        1e-8,
                        "over [" + bounds[0] + ", " + bounds[1] + "] for " + p.printFunc());
            }
        }
    }

    static Stream<Arguments> samplePolynomials() {
        return Stream.of(
                Arguments.of(polynomial(5)),                          // constant
                Arguments.of(polynomial(-3.5)),                       // negative constant
                Arguments.of(polynomial(2, 0)),                       // 2x
                Arguments.of(polynomial(2, 7)),                       // 2x + 7
                Arguments.of(polynomial(3, -2, 5)),                   // quadratic with constant
                Arguments.of(polynomial(1, 0, 0, -1)),                // x³ - 1
                Arguments.of(polynomial(0.5, -1.25, 0, 2.75, -4)),    // quartic, fractional coefficients
                Arguments.of(polynomial(1, 0, 0, 0, 0, 0, 0, 0, 0, 1)) // x⁹ + 1
        );
    }
}
