package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaylorSeriesTests {

    private static final double DELTA = 1e-12;

    /** The polynomial in the given variable with the given coefficients, constant term first. */
    private static PolynomialFunction polynomial(final String variable, final double... coefficients) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int i = 0; i < coefficients.length; i++) {
            if (coefficients[i] != 0) {
                terms.add(new PolynomialTerm(coefficients[i], variable, i));
            }
        }
        return new PolynomialFunction(terms, "f", variable);
    }

    private static UnivariateFunction trig(final TrigonometricFunctionType type, final String variable) {
        return TrigonometricFunction.builder().funcName("t" + variable).varName(variable).trigonometricFunctionType(type)
                .innerFunction(polynomial(variable, 0, 1)).build();
    }
    @Nested
    class OneVariable {

        @Test
        void polynomialIsItsOwnTaylorPolynomial() {
            // x³ - 2x + 5 around 1, degree 3
            final PolynomialFunction f = polynomial("x", 5, -2, 0, 1);
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(f, 1, 3);
            for (final double x : new double[] {-3, 0, 0.5, 2, 10}) {
                assertEquals(f.evaluate(x), taylor.evaluate(x), 1e-9);
            }
        }

        @Test
        void lowerDegreeDropsTheHigherPowers() {
            // x³ - 2x + 5 around 0, degree 1: 5 - 2x
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(polynomial("x", 5, -2, 0, 1), 0, 1);
            assertEquals(5.0, taylor.evaluate(0.0), DELTA);
            assertEquals(3.0, taylor.evaluate(1.0), DELTA);
            assertEquals(-15.0, taylor.evaluate(10.0), DELTA);
        }

        @Test
        void sineAroundZero() {
            // x - x³/6 + x⁵/120
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "x"), 0, 5);
            final double x = 0.3;
            assertEquals(x - x * x * x / 6 + Math.pow(x, 5) / 120, taylor.evaluate(x), DELTA);
        }

        @Test
        void cosineAroundAPointOtherThanZero() {
            // around a: cos a - sin a (x - a) - cos a (x - a)² / 2
            final double a = 1.2;
            final double x = 1.5;
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.COSINE, "x"), a, 2);
            final double h = x - a;
            assertEquals(Math.cos(a) - Math.sin(a) * h - Math.cos(a) * h * h / 2, taylor.evaluate(x), DELTA);
        }

        @Test
        void degreeZeroIsTheValueAtTheCenter() {
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "x"), 2, 0);
            assertEquals(Math.sin(2), taylor.evaluate(-100.0), DELTA);
        }

        @Test
        void keepsTheVariableAndNamesItAfterTheFunction() {
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(trig(TrigonometricFunctionType.SINE, "t"), 0, 3);
            assertEquals("t", taylor.getVarName());
            assertEquals("T3_tt", taylor.getFuncName());
        }

        @Test
        void constantUsesTheVariableX() {
            final UnivariateFunction constant = ConstantFunction.builder().funcName("c").value(3).build();
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(constant, 7, 4);
            assertEquals("x", taylor.getVarName());
            assertEquals(3.0, taylor.evaluate(-1.0), DELTA);
        }

        @Test
        void derivativeThatIsNotFiniteThrows() {
            // √x has an infinite derivative at 0
            final UnivariateFunction root = new SquareRootFunction("r", "x", polynomial("x", 0, 1));
            assertThrows(ArithmeticException.class, () -> TaylorSeries.taylorPolynomial(root, 0, 1));
        }

        @Test
        void derivativesListsTheFunctionAndItsDerivatives() {
            final UnivariateFunction f = Functions.parseUnivariate("1/(1 - x)");
            final List<UnivariateFunction> derivatives = TaylorSeries.derivatives(f, 3);
            assertEquals(4, derivatives.size());
            assertEquals(f, derivatives.get(0));
            // k!/(1 - x)^(k+1) at 0.5
            assertEquals(4, derivatives.get(1).evaluate(0.5), DELTA);
            assertEquals(16, derivatives.get(2).evaluate(0.5), DELTA);
            assertEquals(96, derivatives.get(3).evaluate(0.5), 1e-10);
            assertEquals(List.of(f), TaylorSeries.derivatives(f, 0));
        }

        @Test
        void derivativesRejectsInvalidArguments() {
            assertThrows(NullPointerException.class, () -> TaylorSeries.derivatives(null, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.derivatives(Functions.parseUnivariate("x"), -1));
        }

        @Test
        void invalidArgumentsAreRejected() {
            final UnivariateFunction sin = trig(TrigonometricFunctionType.SINE, "x");
            assertThrows(NullPointerException.class, () -> TaylorSeries.taylorPolynomial(null, 0, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, Double.POSITIVE_INFINITY, 1));
            assertThrows(IllegalArgumentException.class, () -> TaylorSeries.taylorPolynomial(sin, 0, -1));
        }
    }

    @Nested
    @Timeout(10)
    class LargeInputs {

        @Test
        void highDegreeOneVariable() {
            // Σ xᵏ/(k+1) for k up to 120, around 0.1 to degree 120
            final double[] coefficients = new double[121];
            for (int k = 0; k <= 120; k++) {
                coefficients[k] = 1.0 / (k + 1);
            }
            final PolynomialFunction f = polynomial("x", coefficients);
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(f, 0.1, 120);
            for (final double x : new double[] {-0.5, 0, 0.3, 0.9}) {
                assertEquals(f.evaluate(x), taylor.evaluate(x), 1e-9);
            }
        }

        @Test
        void degreeTwentyOfOneOverOneMinusX() {
            // 1/(1 - x) = 1 + x + x² + ... around 0
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(Functions.parseUnivariate("1/(1 - x)"), 0, 20);
            final double[] expected = new double[21];
            java.util.Arrays.fill(expected, 1.0);
            assertEquals(polynomial("x", expected).evaluate(0.5), taylor.evaluate(0.5), 1e-9);
            assertEquals(20, taylor.getDegree());
        }

        @Test
        void degreeTwentyOfTheNaturalLogarithm() {
            // ln(x) = Σ (-1)^(k+1)·(x - 1)ᵏ/k around 1
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(Functions.parseUnivariate("ln(x)"), 1, 20);
            double expected = 0;
            for (int k = 1; k <= 20; k++) {
                expected += (k % 2 == 1 ? 1 : -1) * Math.pow(0.5, k) / k;
            }
            assertEquals(expected, taylor.evaluate(1.5), 1e-9);
        }

        @Test
        void fiftyDerivativesOfARationalFunction() {
            // the 50th derivative of 1/(1 - x) at 0 is 50!
            final List<UnivariateFunction> derivatives = TaylorSeries.derivatives(Functions.parseUnivariate("1/(1 - x)"), 50);
            double factorial = 1;
            for (int k = 1; k <= 50; k++) {
                factorial *= k;
            }
            assertEquals(1, derivatives.get(50).evaluate(0) / factorial, 1e-9);
        }

        @Test
        void degreeTwentyOfTheExponential() {
            // eˣ = Σ xᵏ/k! around 0
            final PolynomialFunction taylor = TaylorSeries.taylorPolynomial(Functions.parseUnivariate("e^x"), 0, 20);
            assertEquals(Math.E, taylor.evaluate(1), 1e-12);
        }
    }

    @Test
    void refusesACenterWhereTheFunctionJumps() {
        for (final String function : List.of("floor(x)", "x - ceil(x)", "floor(x^2)")) {
            assertThrows(ArithmeticException.class,
                    () -> TaylorSeries.taylorPolynomial(Functions.parseUnivariate(function), 1, 2), function);
        }
        assertThrows(ArithmeticException.class,
                () -> TaylorSeries.taylorPolynomial(Functions.parseUnivariate("floor(x)"), 1_000_000, 2));
    }

    @Test
    void expandsAFunctionBetweenItsJumps() {
        final PolynomialFunction polynomial =
                TaylorSeries.taylorPolynomial(Functions.parseUnivariate("floor(x)*x^2"), 2.5, 2);
        assertEquals(2 * 2.7 * 2.7, polynomial.evaluate(2.7), 1e-9);
        assertEquals(3, TaylorSeries.taylorPolynomial(Functions.parseUnivariate("floor(x)"), 3.0005, 2).evaluate(3.1), 1e-9);
    }

    @Test
    void expandsAFunctionVeryCloseToAJump() {
        assertEquals(2, TaylorSeries.taylorPolynomial(Functions.parseUnivariate("floor(x)"), 2 + 5e-11, 2).evaluate(2.5));
    }
}
