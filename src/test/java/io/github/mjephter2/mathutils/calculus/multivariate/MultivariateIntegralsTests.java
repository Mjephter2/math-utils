package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.linalg.RealVector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.Isolated;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Isolated
class MultivariateIntegralsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable Z = new Variable("z");
    private static final double DELTA = 1e-7;

    /** p(x, y) = x·y */
    private static final MultivariatePolynomial XY = polynomial("p", List.of(X, Y), term(1, X, 1, Y, 1));

    /** q(x, y) = x² + y² */
    private static final MultivariatePolynomial X2_PLUS_Y2 = polynomial("q", List.of(X, Y), term(1, X, 2), term(1, Y, 2));

    /** r(x, y, z) = x·y·z */
    private static final MultivariatePolynomial XYZ = polynomial("r", List.of(X, Y, Z),
            new MultivariatePolynomialTerm(Map.of(X, 1.0, Y, 1.0, Z, 1.0), 1.0));

    /** i(x, y) = 1/x + y */
    private static final MultivariatePolynomial INVERSE_X = polynomial("i", List.of(X, Y), term(1, X, -1), term(1, Y, 1));

    private static MultivariatePolynomialTerm term(final double coefficient, final Variable v, final double power) {
        return new MultivariatePolynomialTerm(Map.of(v, power), coefficient);
    }

    private static MultivariatePolynomialTerm term(final double coefficient, final Variable v, final double p, final Variable w, final double q) {
        return new MultivariatePolynomialTerm(Map.of(v, p, w, q), coefficient);
    }

    private static MultivariatePolynomial polynomial(final String name, final List<Variable> variables, final MultivariatePolynomialTerm... terms) {
        return new MultivariatePolynomial(name, variables, false, List.of(terms));
    }

    private static TrigonometricFunction sine(final String variable) {
        return TrigonometricFunction.builder().funcName("sin" + variable).varName(variable)
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(new PolynomialFunction(
                        List.of(new PolynomialTerm(1.0, variable, 1)),
                        "i", variable))
                .build();
    }

    @Nested
    class DoubleIntegrals {

        @Test
        void productOverARectangle() {
            // ∫0^1 ∫0^2 x·y dy dx = 1/2 · 2
            assertEquals(1.0, MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, Y, 0, 2), DELTA);
        }

        @Test
        void sumOfSquaresOverTheUnitSquare() {
            assertEquals(2.0 / 3, MultivariateIntegrals.doubleIntegral(X2_PLUS_Y2, X, 0, 1, Y, 0, 1), DELTA);
        }

        @Test
        void compositionOverARectangle() {
            // ∫0^1 ∫0^1 sin(x·y) dy dx = ∫0^1 (1 - cos x) / x dx = 0.239811742000565
            final MultivariateFunction sinXY = MultivariateFunctions.compose(sine("u"), Map.of(new Variable("u"), XY));
            assertEquals(0.239811742000565, MultivariateIntegrals.doubleIntegral(sinXY, X, 0, 1, Y, 0, 1), DELTA);
        }

        @Test
        void orderOfTheVariablesDoesNotChangeTheValue() {
            assertEquals(MultivariateIntegrals.doubleIntegral(X2_PLUS_Y2, X, 0, 1, Y, -1, 3),
                    MultivariateIntegrals.doubleIntegral(X2_PLUS_Y2, Y, -1, 3, X, 0, 1), DELTA);
        }

        @Test
        void reversedBoundsNegateTheIntegral() {
            assertEquals(-1.0, MultivariateIntegrals.doubleIntegral(XY, X, 1, 0, Y, 0, 2), DELTA);
            assertEquals(1.0, MultivariateIntegrals.doubleIntegral(XY, X, 1, 0, Y, 2, 0), DELTA);
        }

        @Test
        void equalBoundsGiveZero() {
            assertEquals(0.0, MultivariateIntegrals.doubleIntegral(XY, X, 3, 3, Y, 0, 2));
            assertEquals(0.0, MultivariateIntegrals.doubleIntegral(XY, X, 0, 2, Y, 5, 5));
        }
    }

    @Nested
    class TripleIntegrals {

        @Test
        void productOverTheUnitCube() {
            assertEquals(0.125, MultivariateIntegrals.tripleIntegral(XYZ, X, 0, 1, Y, 0, 1, Z, 0, 1), DELTA);
        }

        @Test
        void productOfSinesOverACube() {
            // ∫0^π sin x dx = 2 for each variable
            final MultivariateFunction f = MultivariateFunctions.product(sine("x"),
                    MultivariateFunctions.product(sine("y"), sine("z")));
            assertEquals(8.0, MultivariateIntegrals.tripleIntegral(f, X, 0, Math.PI, Y, 0, Math.PI, Z, 0, Math.PI), 1e-6);
        }
    }

    @Nested
    class AnyNumberOfVariables {

        @Test
        void oneVariable() {
            assertEquals(1.0 / 3, MultivariateIntegrals.integrate(polynomial("s", List.of(X), term(1, X, 2)),
                    List.of(X), RealVector.of(0), RealVector.of(1)), DELTA);
        }

        @Test
        void variableTheFunctionDoesNotHaveMultipliesByItsLength() {
            assertEquals(5.0, MultivariateIntegrals.integrate(XY, List.of(X, Y, Z),
                    RealVector.of(0, 0, -2), RealVector.of(1, 2, 3)), DELTA);
        }

        @Test
        void constantOverABox() {
            assertEquals(2.0 * 3 * 4 * 7, MultivariateIntegrals.integrate(MultivariateFunctions.constant(7),
                    List.of(X, Y, Z), RealVector.of(0, 0, 0), RealVector.of(2, 3, 4)), 1e-6);
        }

        @Test
        void smallerToleranceIsMoreAccurate() {
            final MultivariateFunction sinXY = MultivariateFunctions.compose(sine("u"), Map.of(new Variable("u"), XY));
            final double exact = 0.239811742000565;
            final double fine = MultivariateIntegrals.integrate(sinXY, List.of(X, Y), RealVector.of(0, 0), RealVector.of(1, 1), 1e-12);
            assertEquals(exact, fine, 1e-11);
        }
    }

    @Nested
    class InvalidArguments {

        @Test
        void nullsAreRejected() {
            final List<Variable> variables = List.of(X, Y);
            final RealVector zero = RealVector.of(0, 0);
            assertThrows(NullPointerException.class, () -> MultivariateIntegrals.integrate(null, variables, zero, zero));
            assertThrows(NullPointerException.class, () -> MultivariateIntegrals.integrate(XY, null, zero, zero));
            assertThrows(NullPointerException.class, () -> MultivariateIntegrals.integrate(XY, variables, null, zero));
            assertThrows(NullPointerException.class, () -> MultivariateIntegrals.integrate(XY, variables, zero, null));
            assertThrows(NullPointerException.class,
                    () -> MultivariateIntegrals.integrate(XY, Arrays.asList(X, null), zero, zero));
        }

        @Test
        void noVariablesIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.integrate(XY, List.of(), RealVector.of(0), RealVector.of(1)));
        }

        @Test
        void variableListedTwiceIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, X, 0, 1));
        }

        @Test
        void functionVariableNotIntegratedOverIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.integrate(XY, List.of(X), RealVector.of(0), RealVector.of(1)));
        }

        @Test
        void boundsOfTheWrongSizeAreRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.integrate(XY, List.of(X, Y), RealVector.of(0), RealVector.of(1, 1)));
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.integrate(XY, List.of(X, Y), RealVector.of(0, 0), RealVector.of(1, 1, 1)));
        }

        @Test
        void boundsThatAreNotFiniteAreRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.doubleIntegral(XY, X, 0, Double.POSITIVE_INFINITY, Y, 0, 1));
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, Y, Double.NaN, 1));
        }

        @Test
        void intervalTooWideIsRejected() {
            assertThrows(IllegalArgumentException.class,
                    () -> MultivariateIntegrals.doubleIntegral(XY, X, -Double.MAX_VALUE, Double.MAX_VALUE, Y, 0, 1));
        }

        @Test
        void invalidToleranceIsRejected() {
            for (final double tolerance : new double[] {0, -1e-8, Double.NaN, Double.POSITIVE_INFINITY}) {
                assertThrows(IllegalArgumentException.class, () -> MultivariateIntegrals.integrate(XY, List.of(X, Y),
                        RealVector.of(0, 0), RealVector.of(1, 1), tolerance));
            }
        }

        @Test
        void functionThatIsNotFiniteInTheBoxThrows() {
            // 1/x + y is infinite at x = 0, the midpoint of [-1, 1]
            assertThrows(ArithmeticException.class,
                    () -> MultivariateIntegrals.doubleIntegral(INVERSE_X, X, -1, 1, Y, 0, 1));
        }
    }

    @Nested
    class Logging {

        private final Logger logger = Logger.getLogger(MultivariateIntegrals.LOGGER_NAME);
        private final List<LogRecord> records = Collections.synchronizedList(new ArrayList<>());
        private Level previousLevel;

        private final Handler capture = new Handler() {
            @Override
            public void publish(final LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };

        @BeforeEach
        void attachHandler() {
            MultivariateIntegrals.reset();
            previousLevel = logger.getLevel();
            capture.setLevel(Level.ALL);
            logger.addHandler(capture);
        }

        @AfterEach
        void detachHandler() {
            logger.removeHandler(capture);
            logger.setLevel(previousLevel);
            MultivariateIntegrals.reset();
        }

        private long count(final Level level) {
            return records.stream().filter(r -> r.getLevel() == level).count();
        }

        @Test
        void infoOncePerFunctionClass() {
            logger.setLevel(Level.INFO);
            MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, Y, 0, 1);
            MultivariateIntegrals.doubleIntegral(X2_PLUS_Y2, X, 0, 1, Y, 0, 1);
            assertEquals(1, count(Level.INFO));
            assertTrue(records.get(0).getParameters()[0].toString().contains("MultivariatePolynomial"));
            MultivariateIntegrals.doubleIntegral(MultivariateFunctions.product(XY, sine("x")), X, 0, 1, Y, 0, 1);
            assertEquals(2, count(Level.INFO));
            assertEquals(0, count(Level.FINE));
        }

        @Test
        void fineOnEveryCall() {
            logger.setLevel(Level.FINE);
            MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, Y, 0, 2);
            MultivariateIntegrals.doubleIntegral(XY, X, 0, 1, Y, 0, 2);
            assertEquals(2, count(Level.FINE));
            final Object[] parameters = records.stream().filter(r -> r.getLevel() == Level.FINE).findFirst()
                    .orElseThrow().getParameters();
            assertEquals("p", parameters[0]);
            assertEquals(List.of("x", "y"), parameters[1]);
            assertEquals(RealVector.of(0, 0), parameters[2]);
            assertEquals(RealVector.of(1, 2), parameters[3]);
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void polynomialWithManyTermsOverACube() {
            // Σ x^i·y^j·z^k for i, j, k below 3, over [0, 1]³: (1 + 1/2 + 1/3)³
            final List<MultivariatePolynomialTerm> terms = new ArrayList<>();
            double harmonic = 0;
            for (int i = 0; i < 3; i++) {
                harmonic += 1.0 / (i + 1);
                for (int j = 0; j < 3; j++) {
                    for (int k = 0; k < 3; k++) {
                        terms.add(new MultivariatePolynomialTerm(Map.of(X, (double) i, Y, (double) j, Z, (double) k), 1.0));
                    }
                }
            }
            final MultivariatePolynomial f = new MultivariatePolynomial("f", List.of(X, Y, Z), false, terms);
            assertEquals(harmonic * harmonic * harmonic,
                    MultivariateIntegrals.tripleIntegral(f, X, 0, 1, Y, 0, 1, Z, 0, 1), 1e-6);
        }

        @Test
        void tripleIntegralOfAComposition() {
            // ∫∫∫ sin(x·y·z) over [0, 1]³ = Σ (-1)^k / ((2k+1)! (2k+2)³)
            final MultivariateFunction f = MultivariateFunctions.compose(sine("u"), Map.of(new Variable("u"), XYZ));
            double expected = 0;
            double factorial = 1;
            for (int k = 0; k < 10; k++) {
                if (k > 0) {
                    factorial *= (2 * k) * (2 * k + 1);
                }
                expected += (k % 2 == 0 ? 1 : -1) / (factorial * Math.pow(2 * k + 2, 3));
            }
            assertEquals(expected, MultivariateIntegrals.tripleIntegral(f, X, 0, 1, Y, 0, 1, Z, 0, 1), 1e-7);
        }
    }
}
