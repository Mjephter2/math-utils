package io.github.mjephter2.mathutils.calculus.univariate.roots;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RootFindingTests {

    private static final double SQRT_2 = Math.sqrt(2);
    /** The root of cos x = x */
    private static final double DOTTIE = 0.7390851332151607;
    /** The real root of x³ - 2x - 5 */
    private static final double WALLIS = 2.0945514815423265;

    /** The polynomial with the given coefficients, constant term first. */
    private static PolynomialFunction polynomial(final double... coefficients) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int i = 0; i < coefficients.length; i++) {
            if (coefficients[i] != 0) {
                terms.add(new PolynomialTerm(coefficients[i], "x", i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    /** x² - 2 */
    private static final PolynomialFunction X2_MINUS_2 = polynomial(-2, 0, 1);
    /** x² - 4 */
    private static final PolynomialFunction X2_MINUS_4 = polynomial(-4, 0, 1);
    /** x³ - 2x - 5 */
    private static final PolynomialFunction CUBIC = polynomial(-5, -2, 0, 1);
    /** x */
    private static final PolynomialFunction X = polynomial(0, 1);
    /** x⁹, very flat around its root 0 */
    private static final PolynomialFunction X9 = polynomial(0, 0, 0, 0, 0, 0, 0, 0, 0, 1);
    /** 1/x, infinite at 0 */
    private static final Function INVERSE = RationalFunction.builder().funcName("i").varName("x")
            .numerator(polynomial(1)).denominator(X).build();

    /** cos x - x */
    private static Function cosMinusX() {
        final Function cos = TrigonometricFunction.builder().funcName("c").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.COSINE).innerFunction(X).build();
        return new ComplexFunction("f", "x", List.of(
                new CompositeFunction("a", List.of(cos)),
                new CompositeFunction("b", List.of(polynomial(0, -1)))), false);
    }

    @Nested
    class Bisection {

        @Test
        void findsTheRootInTheInterval() {
            assertEquals(SQRT_2, RootFinding.bisection(X2_MINUS_2, 0, 2), 1e-12);
            assertEquals(-SQRT_2, RootFinding.bisection(X2_MINUS_2, -2, 0), 1e-12);
            assertEquals(DOTTIE, RootFinding.bisection(cosMinusX(), 0, 1), 1e-12);
        }

        @Test
        void boundsInEitherOrder() {
            assertEquals(SQRT_2, RootFinding.bisection(X2_MINUS_2, 2, 0), 1e-12);
        }

        @Test
        void boundWhereTheFunctionIsZeroIsReturned() {
            assertEquals(2.0, RootFinding.bisection(X2_MINUS_4, 2, 5));
            assertEquals(2.0, RootFinding.bisection(X2_MINUS_4, 0, 2));
        }

        @Test
        void midpointWhereTheFunctionIsZeroIsReturned() {
            assertEquals(0.0, RootFinding.bisection(X, -1, 1));
        }

        @Test
        void largerToleranceStopsSooner() {
            assertEquals(SQRT_2, RootFinding.bisection(X2_MINUS_2, 0, 2, 1e-3), 1e-3);
        }

        @Test
        void stopsWhenTheIntervalCannotBeSplit() {
            assertEquals(SQRT_2, RootFinding.bisection(X2_MINUS_2, 0, 2, Double.MIN_VALUE), 1e-15);
            // x² - (1 + 2⁻⁵²) changes sign between the neighbouring doubles -(1 + 2⁻⁵²) and -1,
            // whose midpoint rounds to -1
            final PolynomialFunction f = polynomial(-(1 + Math.ulp(1.0)), 0, 1);
            assertEquals(-1.0, RootFinding.bisection(f, -Math.nextUp(1.0), -1, Double.MIN_VALUE));
        }

        @Test
        void sameSignAtBothBoundsIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> RootFinding.bisection(X2_MINUS_2, 2, 3));
            assertThrows(IllegalArgumentException.class, () -> RootFinding.bisection(X2_MINUS_2, -1, 1));
        }

        @Test
        void functionThatIsNotFiniteThrows() {
            // 1/x changes sign across 0 but has no root; the midpoint 0 is infinite
            assertThrows(ArithmeticException.class, () -> RootFinding.bisection(INVERSE, -1, 1));
        }
    }

    @Nested
    class Newton {

        @Test
        void findsTheRootNearTheGuess() {
            assertEquals(SQRT_2, RootFinding.newton(X2_MINUS_2, 1), 1e-12);
            assertEquals(-SQRT_2, RootFinding.newton(X2_MINUS_2, -5), 1e-12);
            assertEquals(WALLIS, RootFinding.newton(CUBIC, 2), 1e-12);
            assertEquals(DOTTIE, RootFinding.newton(cosMinusX(), 1), 1e-12);
        }

        @Test
        void guessThatIsARootIsReturned() {
            assertEquals(0.0, RootFinding.newton(X, 0));
        }

        @Test
        void largerToleranceStopsSooner() {
            assertEquals(SQRT_2, RootFinding.newton(X2_MINUS_2, 1, 1e-3), 1e-3);
        }

        @Test
        void zeroDerivativeThrows() {
            assertThrows(ArithmeticException.class, () -> RootFinding.newton(X2_MINUS_2, 0));
        }

        @Test
        void stepTooLargeForADoubleThrows() {
            // x² - 1e300 at x = 1e-160: the step is about 1e300 / 2e-160
            assertThrows(ArithmeticException.class, () -> RootFinding.newton(polynomial(-1e300, 0, 1), 1e-160));
        }

        @Test
        void noRealRootThrowsAfterTheLimit() {
            // x² + 1 has no real root, so the steps never settle
            assertThrows(ArithmeticException.class, () -> RootFinding.newton(polynomial(1, 0, 1), 0.5));
        }

        @Test
        void functionThatIsNotFiniteThrows() {
            assertThrows(ArithmeticException.class, () -> RootFinding.newton(INVERSE, 0));
        }
    }

    @Nested
    class Brent {

        @Test
        void findsTheRootInTheInterval() {
            assertEquals(WALLIS, RootFinding.brent(CUBIC, 2, 3), 1e-12);
            assertEquals(SQRT_2, RootFinding.brent(X2_MINUS_2, 0, 2), 1e-12);
            assertEquals(DOTTIE, RootFinding.brent(cosMinusX(), 0, 1), 1e-12);
            assertEquals(WALLIS, RootFinding.findRoot(CUBIC, -10, 10), 1e-12);
        }

        @Test
        void boundsInEitherOrder() {
            assertEquals(WALLIS, RootFinding.brent(CUBIC, 3, 2), 1e-12);
        }

        @Test
        void flatFunctionFallsBackToBisection() {
            assertEquals(0.0, RootFinding.brent(X9, -1, 1.5), 1e-12);
            assertEquals(0.0, RootFinding.brent(X9, -1.5, 1), 1e-12);
        }

        @Test
        void boundWhereTheFunctionIsZeroIsReturned() {
            assertEquals(2.0, RootFinding.brent(X2_MINUS_4, 2, 5));
            assertEquals(2.0, RootFinding.brent(X2_MINUS_4, 0, 2));
        }

        @Test
        void largerToleranceStopsSooner() {
            assertEquals(WALLIS, RootFinding.brent(CUBIC, 2, 3, 1e-3), 1e-3);
        }

        @Test
        void sameSignAtBothBoundsIsRejected() {
            assertThrows(IllegalArgumentException.class, () -> RootFinding.brent(CUBIC, 3, 4));
        }

        @Test
        void functionThatIsNotFiniteThrows() {
            assertThrows(ArithmeticException.class, () -> RootFinding.brent(INVERSE, -1, 1));
        }
    }

    @Nested
    class InvalidArguments {

        @Test
        void nullFunctionIsRejected() {
            assertThrows(NullPointerException.class, () -> RootFinding.bisection(null, 0, 1));
            assertThrows(NullPointerException.class, () -> RootFinding.newton(null, 0));
            assertThrows(NullPointerException.class, () -> RootFinding.brent(null, 0, 1));
        }

        @Test
        void pointsThatAreNotFiniteAreRejected() {
            for (final double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
                assertThrows(IllegalArgumentException.class, () -> RootFinding.bisection(X2_MINUS_2, bad, 0));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.bisection(X2_MINUS_2, 0, bad));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.newton(X2_MINUS_2, bad));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.brent(X2_MINUS_2, bad, 0));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.brent(X2_MINUS_2, 0, bad));
            }
        }

        @Test
        void invalidToleranceIsRejected() {
            for (final double bad : new double[] {0, -1e-9, Double.NaN, Double.POSITIVE_INFINITY}) {
                assertThrows(IllegalArgumentException.class, () -> RootFinding.bisection(X2_MINUS_2, 0, 2, bad));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.newton(X2_MINUS_2, 1, bad));
                assertThrows(IllegalArgumentException.class, () -> RootFinding.brent(X2_MINUS_2, 0, 2, bad));
            }
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void highDegreePolynomial() {
            // x^1001 - 2: root 2^(1/1001)
            final double[] coefficients = new double[1002];
            coefficients[0] = -2;
            coefficients[1001] = 1;
            final PolynomialFunction f = polynomial(coefficients);
            final double root = Math.pow(2, 1.0 / 1001);
            assertEquals(root, RootFinding.brent(f, 0, 2), 1e-12);
            assertEquals(root, RootFinding.bisection(f, 0, 2), 1e-12);
            assertEquals(root, RootFinding.newton(f, 1.01), 1e-12);
        }

        @Test
        void manyRoots() {
            // x - c for 20,000 values of c
            for (int i = 0; i < 20_000; i++) {
                final double c = i * 0.37 - 3000;
                assertEquals(c, RootFinding.findRoot(polynomial(-c, 1), -4000, 6000), 1e-9);
            }
        }
    }
}
