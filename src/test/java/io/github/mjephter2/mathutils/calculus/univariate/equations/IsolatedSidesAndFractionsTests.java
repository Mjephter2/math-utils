package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for equations where numbers sit beside a logarithm, square root or fraction, such as
 * ln(x) - 2 = 0, and for equations with a fraction of polynomials on one side.
 */
public class IsolatedSidesAndFractionsTests {

    private static final double DELTA = 1e-12;

    private static EquationSolution solve(final String text) {
        return Functions.parseEquation(text).solve();
    }

    private static Solution<EquationSolution> steps(final String text) {
        return Functions.solveEquationWithSteps(text);
    }

    private static List<String> rules(final Solution<EquationSolution> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x");
    }

    private static CompositeFunction term(final UnivariateFunction... factors) {
        return new CompositeFunction("t", List.of(factors));
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("c", value);
    }

    private static EquationSolution solve(final UnivariateFunction left, final UnivariateFunction right) {
        return GeneralEquation.builder().leftSide(left).rightSide(right).build().solve();
    }

    @Nested
    class NumbersMovedAcross {

        @Test
        void logMinusANumberEqualToZero() {
            final EquationSolution solution = solve("ln(x) - 2 = 0");
            assertEquals("{e^2}", solution.toString());
            assertEquals(Math.exp(2), solution.roots().keySet().iterator().next(), 1e-12 * Math.exp(2));
        }

        @Test
        void squareRootMinusANumberEqualToZero() {
            assertEquals("{4}", solve("sqrt(x) - 2 = 0").toString());
        }

        @Test
        void numberWrittenBeforeTheLogarithm() {
            assertEquals("{e^3}", solve("2 + ln(x) = 5").toString());
        }

        @Test
        void numbersOnBothSides() {
            assertEquals("{63}", solve("sqrt(x + 1) - 3 = 5").toString());
            assertEquals("{63}", solve("1 + sqrt(x + 1) - 3 = 5 + 1").toString());
        }

        @Test
        void termWithTheVariableOnTheRight() {
            assertEquals("{63}", solve("5 = sqrt(x + 1) - 3").toString());
            assertEquals("{e^3}", solve("5 = 2 + ln(x)").toString());
        }

        @Test
        void coefficientIsDividedOut() {
            assertEquals("{4}", solve("3*sqrt(x) + 1 = 7").toString());
            assertEquals("{e^(2/3)}", solve("3*ln(x) - 2 = 0").toString());
        }

        @Test
        void negativeCoefficient() {
            assertEquals("{e^2}", solve("4 - 2*ln(x) = 0").toString());
        }

        @Test
        void commonLogarithm() {
            assertEquals("{100}", solve("log(x) - 2 = 0").toString());
        }

        @Test
        void noSolutionStaysEmpty() {
            assertTrue(solve("sqrt(x) + 3 = 1").isEmpty());
        }

        @Test
        void fractionMinusANumber() {
            assertEquals("{1/2}", solve("1/x - 2 = 0").toString());
        }

        @Test
        void sumOfNumbersOnTheOtherSideOfALoneLogarithm() {
            final ComplexFunction five = new ComplexFunction("s", "x", List.of(term(constant(2)), term(constant(3))));
            assertEquals("{e^5}", solve(new NaturalLogFunction("l", "x", x()), five).toString());
        }

        @Test
        void numberFactorWrittenAsAPolynomial() {
            final PolynomialFunction three = PolynomialFunction.constant(3, "k", "x");
            final ComplexFunction left = new ComplexFunction("s", "x",
                    List.of(term(three, new SquareRootFunction("r", "x", x())), term(constant(-6))));
            assertEquals("{4}", solve(left, constant(0)).toString());
        }

        @Test
        void manyNumbersBesideTheLogarithm() {
            final List<CompositeFunction> terms = new ArrayList<>();
            terms.add(term(new NaturalLogFunction("l", "x", x())));
            for (int i = 0; i < 5000; i++) {
                terms.add(term(constant(i % 2 == 0 ? 1 : -1)));
            }
            terms.add(term(constant(-2)));
            final ComplexFunction left = new ComplexFunction("s", "x", terms);
            assertEquals("{e^2}", solve(left, constant(0)).toString());
        }
    }

    @Nested
    class StillUnsupported {

        @Test
        void twoTermsWithTheVariable() {
            assertThrows(UnsupportedOperationException.class, () -> solve("sqrt(x) + x = 2"));
        }

        @Test
        void loneFunctionWithNoSolver() {
            final UnsupportedOperationException error =
                    assertThrows(UnsupportedOperationException.class, () -> solve("sin(x) - 0.5 = 0"));
            assertTrue(error.getMessage().contains("TrigonometricFunction = ConstantFunction"), error.getMessage());
        }

        @Test
        void productOfTwoFunctionsWithTheVariable() {
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(
                    term(new SquareRootFunction("r", "x", x()), new NaturalLogFunction("l", "x", x())),
                    term(constant(-1))));
            assertThrows(UnsupportedOperationException.class, () -> solve(left, constant(0)));
        }

        @Test
        void productOfAPolynomialAndALogarithm() {
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(
                    term(x(), new NaturalLogFunction("l", "x", x())), term(constant(-1))));
            assertThrows(UnsupportedOperationException.class, () -> solve(left, constant(0)));
        }

        @Test
        void fractionEqualToAFunctionWithNoSolver() {
            assertThrows(UnsupportedOperationException.class, () -> solve("1/x = sin(x)"));
            assertThrows(UnsupportedOperationException.class, () -> solve("sin(x) = 1/x"));
        }

        @Test
        void termMultipliedByZero() {
            // 0·ln(x) - 1 is -1 wherever it is defined, so it is never 0
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(
                    term(constant(0), new NaturalLogFunction("l", "x", x())), term(constant(-1))));
            assertTrue(solve(left, constant(0)).isEmpty());
        }

        @Test
        void onlyVariableTermMultipliedByZero() {
            // 0·ln(x) - 1 = 2 has no term left that can be 3
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(
                    term(constant(0), new NaturalLogFunction("l", "x", x())), term(constant(-1))));
            assertThrows(UnsupportedOperationException.class, () -> solve(left, constant(2)));
        }

        @Test
        void zeroTimesAFractionIsANumber() {
            // 0·(1/x) + ln(x) = 2 is ln(x) = 2
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(
                    term(constant(0), new RationalFunction(constant(1), x(), "r", "x")),
                    term(new NaturalLogFunction("l", "x", x()))));
            assertEquals("{e^2}", solve(left, constant(2)).toString());
        }

        @Test
        void fractionWithANumeratorThatIsNotAPolynomial() {
            final UnsupportedOperationException error =
                    assertThrows(UnsupportedOperationException.class, () -> solve("sin(x)/x = 1"));
            assertTrue(error.getMessage().contains("numerator and denominator are polynomials"), error.getMessage());
        }

        @Test
        void fractionWithADenominatorThatIsNotAPolynomial() {
            assertThrows(UnsupportedOperationException.class, () -> solve("x/sin(x) = 1"));
        }
    }

    @Nested
    class Fractions {

        @Test
        void fractionEqualToZero() {
            assertEquals("{1}", solve("(x - 1)/(x + 2) = 0").toString());
        }

        @Test
        void fractionEqualToANumber() {
            assertEquals("{-7/2}", solve("(x - 1)/(x + 2) = 3").toString());
        }

        @Test
        void fractionOnTheRight() {
            assertEquals("{-1, 1}", solve("x = 1/x").toString());
        }

        @Test
        void solutionThatMakesTheDenominatorZeroIsThrownOut() {
            assertTrue(solve("(x^2 - 1)/(x - 1) = 2").isEmpty());
            assertEquals("{-1}", solve("(x^2 - 1)/(x - 1) = 0").toString());
        }

        @Test
        void exactIrrationalSolutions() {
            final EquationSolution solution = solve("1/(x^2 - 2) = 1");
            assertEquals("{-√3, √3}", solution.toString());
            assertEquals(Math.sqrt(3), solution.roots().keySet().stream().toList().get(1), DELTA);
        }

        @Test
        void fractionEqualToThePolynomialItSimplifiesTo() {
            final EquationSolution solution = solve("(x^2 - 1)/(x - 1) = x + 1");
            assertTrue(solution.roots().isEmpty());
            assertFalse(solution.intervals().contains(1.0));
            assertTrue(solution.intervals().contains(0.0));
            assertTrue(solution.intervals().contains(1.0 + 1e-9));
        }

        @Test
        void fractionEqualToSomethingItNeverEquals() {
            assertTrue(solve("1/x = 0").isEmpty());
        }

        @Test
        void solutionsKnownOnlyAsDecimals() {
            // x(x^5 - x - 1) / (x^5 - x - 1) = 0: the quintic's root makes the denominator 0
            assertEquals("{0}", solve("(x^6 - x^2 - x)/(x^5 - x - 1) = 0").toString());
            // (x^5 - x - 1) / x = 0 has one real solution, about 1.1673
            final EquationSolution quintic = solve("(x^5 - x - 1)/x = 0");
            assertEquals(1, quintic.roots().size());
            final double root = quintic.roots().keySet().iterator().next();
            assertEquals(0, Math.pow(root, 5) - root - 1, 1e-9);
            assertTrue(quintic.exactValues().isEmpty());
        }

        @Test
        void highDegreeFraction() {
            // (x^40 - 1)/(x - 1) = 0: of the real roots ±1, 1 makes the denominator 0
            assertEquals("{-1}", solve("(x^40 - 1)/(x - 1) = 0").toString());
        }
    }

    @Nested
    class Steps {

        @Test
        void isolateComesFirstForALogarithm() {
            final Solution<EquationSolution> solution = steps("ln(x) - 2 = 0");
            assertEquals("{e^2}", solution.result().toString());
            final Step first = solution.steps().get(0);
            assertEquals("equation.isolate", first.rule());
            assertEquals("\\ln\\left(x\\right) = 2", first.latex());
            assertEquals("logEquation.undoLog", solution.steps().get(1).rule());
        }

        @Test
        void isolateWritesEachKindOfLogarithm() {
            assertEquals("\\log\\left(x\\right) = 2", steps("log(x) - 2 = 0").steps().get(0).latex());
            final LogFunction base2 = LogFunction.builder().funcName("l").varName("x").base(2).body(x()).build();
            final ComplexFunction left = new ComplexFunction("s", "x", List.of(term(base2), term(constant(-3))));
            final Solution<EquationSolution> solution =
                    GeneralEquation.builder().leftSide(left).rightSide(constant(0)).build().solveWithSteps();
            assertEquals("{8}", solution.result().toString());
            assertEquals("\\log_{2}\\left(x\\right) = 3", solution.steps().get(0).latex());
        }

        @Test
        void isolateForASquareRootWithAFractionOnTheRight() {
            final Solution<EquationSolution> solution = steps("3*sqrt(x + 1) - 2 = 0");
            assertEquals("{-5/9}", solution.result().toString());
            assertEquals("\\sqrt{x + 1} = \\frac{2}{3}", solution.steps().get(0).latex());
            assertEquals("sqrtEquation.square", solution.steps().get(1).rule());
        }

        @Test
        void isolateThenClearTheDenominator() {
            final Solution<EquationSolution> solution = steps("1/x - 2 = 0");
            assertEquals(List.of("equation.isolate", "fractionEquation.clearDenominator", "equation.moveTermsLeft",
                    "linear.moveConstant", "linear.divide"), rules(solution));
            assertEquals("\\frac{1}{x} = 2", solution.steps().get(0).latex());
            assertEquals("1 = 2x", solution.steps().get(1).latex());
        }

        @Test
        void fractionWithNothingThrownOut() {
            final Solution<EquationSolution> solution = steps("(x - 1)/(x + 2) = 0");
            assertEquals(List.of("fractionEquation.clearDenominator", "linear.addConstant"), rules(solution));
            assertEquals("x - 1 = 0", solution.steps().get(0).latex());
        }

        @Test
        void fractionWithASolutionThrownOut() {
            final Solution<EquationSolution> solution = steps("(x^2 - 1)/(x - 1) = 2");
            final List<String> rules = rules(solution);
            assertEquals("fractionEquation.clearDenominator", rules.get(0));
            assertEquals(List.of("fractionEquation.excluded", "fractionEquation.solutions"),
                    rules.subList(rules.size() - 2, rules.size()));
            final Step excluded = solution.steps().get(rules.size() - 2);
            assertEquals("x = 1 \\Rightarrow x - 1 = 0", excluded.latex());
            assertEquals(Map.of("variable", "x", "candidate", "1"), excluded.values());
            assertEquals("x \\in \\varnothing", solution.steps().get(rules.size() - 1).latex());
        }

        @Test
        void solutionThrownOutThatIsKnownOnlyAsADecimal() {
            final Solution<EquationSolution> solution = steps("(x^6 - x^2 - x)/(x^5 - x - 1) = 0");
            assertEquals("{0}", solution.result().toString());
            final Step excluded = solution.steps().stream()
                    .filter(step -> step.rule().equals("fractionEquation.excluded")).findFirst().orElseThrow();
            assertTrue(excluded.latex().startsWith("x = 1.1673 \\Rightarrow"), excluded.latex());
            assertEquals("1.1673", excluded.values().get("candidate"));
        }

        @Test
        void fractionEqualToThePolynomialItSimplifiesTo() {
            final Solution<EquationSolution> solution = steps("(x^2 - 1)/(x - 1) = x + 1");
            final List<String> rules = rules(solution);
            assertEquals("fractionEquation.solutions", rules.get(rules.size() - 1));
            assertEquals("x \\in (-\\infty, 1) \\cup (1, \\infty)", solution.steps().get(rules.size() - 1).latex());
        }

        @Test
        void fractionOnTheRight() {
            final Solution<EquationSolution> solution = steps("x = 1/x");
            assertEquals("{-1, 1}", solution.result().toString());
            assertEquals("1 = x^{2}", solution.steps().get(0).latex());
        }

        @Test
        void highDegreeFractionHasNoPolynomialSteps() {
            final Solution<EquationSolution> solution = steps("(x^40 - 1)/(x - 1) = 0");
            assertEquals(List.of("fractionEquation.clearDenominator", "fractionEquation.excluded",
                    "fractionEquation.solutions"), rules(solution));
        }
    }
}
