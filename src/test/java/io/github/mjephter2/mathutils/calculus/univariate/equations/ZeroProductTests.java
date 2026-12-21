package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for equations with 0 on one side and a product, a power, a fraction whose numerator is not
 * a polynomial, or a sum whose terms share a power on the other, such as the derivatives that give
 * the peaks and valleys of e^(x² + 1) and x·e^(-x).
 */
public class ZeroProductTests {

    private static final ConstantFunction ZERO = new ConstantFunction("z", 0);

    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x");
    }

    private static PolynomialFunction one() {
        return PolynomialFunction.constant(1, "p", "x");
    }

    private static PolynomialFunction square() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 2))), "p", "x");
    }

    private static NaturalLogFunction ln() {
        return new NaturalLogFunction("l", "x", x());
    }

    private static ExponentialFunction power(final double base) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(base).exponent(x()).build();
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("t", List.of(factors));
    }

    private static GeneralEquation equation(final UnivariateFunction left, final UnivariateFunction right) {
        return GeneralEquation.builder().leftSide(left).rightSide(right).build();
    }

    /** {@return the solution of f = 0, where f is the function or, after "d:", its derivative} */
    private static String zerosOf(final String text) {
        final UnivariateFunction function = text.startsWith("d:")
                ? Functions.parseUnivariate(text.substring(2)).derivative() : Functions.parseUnivariate(text);
        return equation(function, ZERO).solve().toString();
    }

    @Nested
    class Products {

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
                // peaks and valleys: where the derivative is 0
                "d:e^(x^2 + 1); {0}",
                "d:exp(-x^2); {0}",
                "d:2^(x^2 - 2x); {1}",
                // a factor that is 0 outside the domain gives no solution
                "x*ln(x); {1}",
                "(x - 2)*sqrt(x); {0, 2}",
                "3*ln(x); {1}",
                "(x^2 - 2)*exp(x); {-√2, √2}",
                // a power is never 0
                "exp(x); ∅",
                "5*exp(x); ∅"})
        void productIsZeroWhereAFactorIs(final String function, final String expected) {
            assertEquals(expected, zerosOf(function), function);
        }

        @Test
        void zeroOnTheLeft() {
            assertEquals("{1}", equation(ZERO, Functions.parseUnivariate("x*ln(x)")).solve().toString());
        }

        @Test
        void multiplicitiesOfEqualRootsAreAdded() {
            final EquationSolution solution = equation(product(x(), x(), power(Math.E)), ZERO).solve();
            assertEquals(2, solution.roots().get(0.0));
        }

        @Test
        void rootKnownOnlyAsADecimal() {
            final EquationSolution solution = equation(Functions.parseUnivariate("(x^5 - x - 1)*exp(x)"), ZERO).solve();
            assertEquals(1, solution.roots().size());
            final double root = solution.roots().keySet().iterator().next();
            assertEquals(0, Math.pow(root, 5) - root - 1, 1e-9);
            assertTrue(solution.exactValues().isEmpty());
        }

        @Test
        void factorThatIsZeroEverywhere() {
            final NaturalLogFunction lnOfOne = new NaturalLogFunction("l", "x", one());
            final UnsupportedOperationException error = assertThrows(UnsupportedOperationException.class,
                    () -> equation(product(x(), lnOfOne), ZERO).solve());
            assertTrue(error.getMessage().contains("0 on a whole interval"), error.getMessage());
        }

        @Test
        void powerWithANegativeBaseIsNotSolved() {
            assertThrows(UnsupportedOperationException.class, () -> equation(power(-2), ZERO).solve());
            assertThrows(UnsupportedOperationException.class,
                    () -> equation(product(new ConstantFunction("c", 2), power(-2)), ZERO).solve());
        }

        @Test
        void productMultipliedByZeroIsNotTakenApart() {
            final CompositeFunction zeroTimesLog = product(new ConstantFunction("c", 0),
                    new NaturalLogFunction("l", "x", x()));
            assertThrows(UnsupportedOperationException.class, () -> equation(zeroTimesLog, ZERO).solve());
        }

        @Test
        void factorWithNoSolver() {
            assertThrows(UnsupportedOperationException.class, () -> zerosOf("x*sin(x)"));
        }

        @Test
        void productNotEqualToZeroIsNotTakenApart() {
            assertThrows(UnsupportedOperationException.class,
                    () -> equation(Functions.parseUnivariate("x*ln(x)"), new ConstantFunction("c", 1)).solve());
        }

        @Test
        void manyFactors() {
            final List<UnivariateFunction> factors = new ArrayList<>();
            for (int k = 1; k <= 300; k++) {
                factors.add(Functions.parseUnivariate("x - " + k));
                factors.add(power(Math.E));
            }
            final CompositeFunction many = new CompositeFunction("t", factors);
            assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
                final EquationSolution solution = equation(many, ZERO).solve();
                assertEquals(300, solution.roots().size());
                assertEquals(300, solution.exactValues().size());
            });
        }
    }

    @Nested
    class Fractions {

        @Test
        void numeratorThatIsNotAPolynomial() {
            // the derivative of √(4 - x²): its numerator is 0 at 0 and ±2, where the denominator is 0
            assertEquals("{0}", zerosOf("d:sqrt(4 - x^2)"));
        }

        @Test
        void numeratorMultipliedByZeroIsNotTakenApart() {
            final RationalFunction fraction = new RationalFunction(
                    product(new ConstantFunction("c", 0), new NaturalLogFunction("l", "x", x())), x(), "f", "x");
            assertThrows(UnsupportedOperationException.class, () -> equation(fraction, ZERO).solve());
        }

        @Test
        void polynomialNumeratorsStillClearTheDenominator() {
            final Solution<EquationSolution> solution = equation(Functions.parseUnivariate("d:ln(x^2 + 1)".substring(2))
                    .derivative(), ZERO).solveWithSteps();
            assertEquals("{0}", solution.result().toString());
            assertEquals("fractionEquation.clearDenominator", solution.steps().get(0).rule());
        }
    }

    @Nested
    class SumsSharingAPower {

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
                "d:x * exp(-x); {1}",
                "d:x^2 * exp(x); {-2, 0}",
                "d:(x^2 - 3) * exp(x); {-3, 1}"})
        void thePowerIsDividedOut(final String function, final String expected) {
            assertEquals(expected, zerosOf(function), function);
        }

        @Test
        void powerOfAnotherBaseLeavesADecimalCoefficient() {
            // the derivative of x·2^x is 2^x·(1 + ln(2)·x); ln(2) is only known as a decimal
            final EquationSolution solution = equation(Functions.parseUnivariate("x * 2^x").derivative(), ZERO).solve();
            assertEquals(1, solution.roots().size());
            assertEquals(-1 / Math.log(2), solution.roots().keySet().iterator().next(), 1e-12);
        }

        @Test
        void sumOfPowersOfTheSameBase() {
            // x·e^x + x·e^(2x) is x·e^x·(1 + e^x), and 1 + e^x is never 0
            assertEquals("{0}", zerosOf("x*exp(x) + x*exp(2x)"));
        }

        @Test
        void sumThatIsAPolynomialOnceAZeroTermIsDropped() {
            // 0·ln(x) + x² - x is x² - x where ln(x) is defined, so 0 is left out
            final ComplexFunction sum = new ComplexFunction("s", "x", List.of(
                    product(ZERO, ln()), product(square()), product(new ConstantFunction("c", -1), x())));
            assertEquals("{1}", equation(sum, ZERO).solve().toString());
        }

        @Test
        void likeTermsAreAddedFirst() {
            // ln(x) + ln(x) - 2 is 2ln(x) - 2
            final ComplexFunction sum = new ComplexFunction("s", "x", List.of(
                    product(ln()), product(ln()), product(new ConstantFunction("c", -2))));
            assertEquals("{e}", equation(sum, ZERO).solve().toString());
        }

        @Test
        void likeTermsThatCancel() {
            // x·ln(x) - x·ln(x) + x² - x is x·(x - 1), and 0 is outside the domain of ln(x)
            final ComplexFunction sum = new ComplexFunction("s", "x", List.of(
                    product(x(), ln()), product(new ConstantFunction("c", -1), x(), ln()),
                    product(square()), product(new ConstantFunction("c", -1), x())));
            assertEquals("{1}", equation(sum, ZERO).solve().toString());
        }

        @Test
        void sumOfTermsMultipliedByZero() {
            // 0·ln(x) + 0·x·ln(x) is 0 wherever it is defined
            final ComplexFunction sum = new ComplexFunction("s", "x", List.of(product(ZERO, ln()), product(ZERO, x(), ln())));
            assertThrows(UnsupportedOperationException.class, () -> equation(sum, ZERO).solve());
        }

        @Test
        void likeTermsThatAllCancel() {
            // x·ln(x) - x·ln(x) is 0 wherever it is defined
            final ComplexFunction sum = new ComplexFunction("s", "x", List.of(
                    product(x(), ln()), product(new ConstantFunction("c", -1), x(), ln())));
            assertThrows(UnsupportedOperationException.class, () -> equation(sum, ZERO).solve());
        }

        @Test
        void sumWhoseRestIsNotAPolynomial() {
            // e^x·(ln(x) + 1) is 0 where ln(x) = -1
            assertEquals("{e^(-1)}", zerosOf("exp(x)*ln(x) + exp(x)"));
        }
    }

    @Nested
    class TermsThatAreNumbers {

        @Test
        void productOfAPolynomialAndItsReciprocal() {
            // the derivative of x·ln(x) is ln(x) + x·(1/x), which is ln(x) + 1 for x > 0
            assertEquals("{e^(-1)}", zerosOf("d:x*ln(x)"));
            assertEquals("{e^(-1)}", Functions.parseEquation("ln(x) + x*(1/x) = 0").solve().toString());
        }

        @Test
        void solutionWhereATermIsUndefinedIsThrownOut() {
            final Solution<EquationSolution> solution =
                    Functions.solveEquationWithSteps("sqrt(x) + (x - 1)*(1/(x - 1)) = 2");
            assertTrue(solution.result().isEmpty());
            final List<Step> steps = solution.steps();
            assertEquals("equation.whereDefined", steps.get(steps.size() - 1).rule());
            assertEquals("x \\in \\varnothing", steps.get(steps.size() - 1).latex());
        }

        @Test
        void termsThatAreNotNumbers() {
            // x·(1/x²) and (x + 1)·(1/(x - 1)) keep the variable, so two terms have it
            assertThrows(UnsupportedOperationException.class,
                    () -> Functions.parseEquation("ln(x) + x*(1/x^2) = 0").solve());
            assertThrows(UnsupportedOperationException.class,
                    () -> Functions.parseEquation("ln(x) + (x + 1)*(1/(x - 1)) = 0").solve());
            assertThrows(UnsupportedOperationException.class,
                    () -> Functions.parseEquation("ln(x) + x*(sin(x)/x) = 0").solve());
            assertThrows(UnsupportedOperationException.class,
                    () -> Functions.parseEquation("ln(x) + x*(sin(x)/(x + 1)) = 0").solve());
            assertThrows(UnsupportedOperationException.class,
                    () -> Functions.parseEquation("ln(x) + x*(x/sin(x)) = 0").solve());
        }

        @Test
        void solutionKnownOnlyAsADecimal() {
            // ln(x^5 - x - 1) = 0 gives x^5 - x - 2 = 0, solved only as a decimal
            final EquationSolution solution = Functions.parseEquation("ln(x^5 - x - 1) + 1 = 1").solve();
            assertEquals(1, solution.roots().size());
            final double root = solution.roots().keySet().iterator().next();
            assertEquals(0, Math.pow(root, 5) - root - 2, 1e-9);
        }

        @Test
        void termThatIsZero() {
            final CompositeFunction zeroTerm = product(new ConstantFunction("c", 0),
                    new RationalFunction(x(), x(), "f", "x"));
            final ComplexFunction left = new ComplexFunction("s", "x",
                    List.of(product(new NaturalLogFunction("l", "x", x())), zeroTerm));
            assertEquals("{1}", equation(left, ZERO).solve().toString());
        }

        @Test
        void equationThatHoldsEverywhereKeepsOnlyWhereItIsDefined() {
            final NaturalLogFunction lnOfOne = new NaturalLogFunction("l", "x", one());
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(product(lnOfOne),
                    product(new ConstantFunction("c", 1))));
            assertEquals("(-∞, ∞)", equation(left, new ConstantFunction("c", 1)).solve().toString());
            // x·(1/x) is 1 wherever it is defined, which is everywhere but x = 0
            final CompositeFunction reciprocal = product(x(), new RationalFunction(one(), product(x()), "f", "x"));
            final ComplexFunction withReciprocal = new ComplexFunction("s", "x", List.of(product(lnOfOne), reciprocal));
            assertEquals(RealSet.of(Range.lessThan(0), Range.greaterThan(0)),
                    equation(withReciprocal, new ConstantFunction("c", 1)).solve().solutionSet());
        }
    }

    @Nested
    class Steps {

        @Test
        void productGivesItsSolutionsInOneStep() {
            final Solution<EquationSolution> solution =
                    equation(Functions.parseUnivariate("(x - 2)*sqrt(x)"), ZERO).solveWithSteps();
            assertEquals(1, solution.steps().size());
            assertEquals("equation.zeroProduct", solution.steps().get(0).rule());
            assertEquals("x \\in \\{0, 2\\}", solution.steps().get(0).latex());
        }

        @Test
        void exactAndDecimalSolutionsAndNone() {
            assertEquals("x \\in \\{-\\sqrt{2}, \\sqrt{2}\\}", equation(Functions.parseUnivariate("(x^2 - 2)*exp(x)"),
                    ZERO).solveWithSteps().steps().get(0).latex());
            assertTrue(equation(Functions.parseUnivariate("(x^5 - x - 1)*exp(x)"), ZERO).solveWithSteps().steps()
                    .get(0).latex().startsWith("x \\in \\{1.167"));
            assertEquals("x \\in \\varnothing",
                    equation(Functions.parseUnivariate("exp(x)"), ZERO).solveWithSteps().steps().get(0).latex());
        }

        @Test
        void sharedPowerIsDividedOutThenThePolynomialSolved() {
            final Solution<EquationSolution> solution =
                    equation(Functions.parseUnivariate("x * exp(-x)").derivative(), ZERO).solveWithSteps();
            assertEquals("equation.commonPower", solution.steps().get(0).rule());
            assertEquals("-x + 1 = 0", solution.steps().get(0).latex());
            assertEquals("linear.divide", solution.steps().get(solution.steps().size() - 1).rule());
        }
    }
}
