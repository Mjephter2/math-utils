package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link GeneralEquation#solveComplex()}, {@link GeneralEquation#solveComplexWithSteps()} and
 * {@link Functions#solveComplexEquationWithSteps(String)}: polynomials, and fractions of them, equal
 * to each other.
 */
class ComplexFractionEquationTests {

    private static ComplexSolution solve(final String text) {
        final ComplexSolution solution = Functions.parseEquation(text).solveComplex();
        assertEquals(solution, Functions.solveComplexEquationWithSteps(text).result(), "the steps end with the same answer");
        return solution;
    }

    private static List<String> rules(final String text) {
        final Solution<ComplexSolution> solved = Functions.solveComplexEquationWithSteps(text);
        solved.steps().forEach(step -> assertFalse(Explanations.of(step).isBlank()));
        return solved.steps().stream().map(Step::rule).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 + 1 = 0         | {-i, i}",
        "x^2 = -2            | {-i√2, i√2}",
        "(x + 1)^2 = -4      | {-1 - 2i, -1 + 2i}",
        "x^2 - 4 = 0         | {-2, 2}",
        "x^2 + 1 = 2x        | {1 (×2)}",
        "2x = 3              | {3/2}",
        "t^3 = 1             | {-1/2 - i√3/2, -1/2 + i√3/2, 1}",
        "x^4 = 1             | {-1, -i, i, 1}",
        "x^3 + x^2 + 1 = x^3 | {-i, i}",
        "1 = 0               | ∅",
        "5 = 5               | ℂ",
        "x + 1 = 1 + x       | ℂ",
    })
    void polynomialsGiveEveryRoot(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1/x = -x                       | {-i, i}",
        "-x = 1/x                       | {-i, i}",
        "x + 1/x = 0                    | {-i, i}",
        "x^(-2) = -1                    | {-i, i}",
        "1/x/x = -1                     | {-i, i}",
        "(1/x)^2 = -1                   | {-i, i}",
        "(x + 1/x)^2 = 0                | {-i (×2), i (×2)}",
        "1/(x^2 + 1) + 1 = 0            | {-i√2, i√2}",
        "2/x + 3/(x + 1) = 1            | {2 - √6, 2 + √6}",
        "1/(x + 1/x) = 2                | {1/4 - i√15/4, 1/4 + i√15/4}",
        "3*(1/x) = -3x                  | {-i, i}",
        "x^2/(x - 3) = -1/(x - 3)       | {-i, i}",
        "1/(x - 3) + x^2/(x - 3) = 0    | {-i, i}",
        "1/x = 0                        | ∅",
    })
    void fractionsAreClearedFirst(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(x^3 + x)/(x^2 + 1) = 0             | {0}",
        "(x^2 + 1)/(x - 5) = 0               | {-i, i}",
        "(x^2 - 1)/(x - 1) = 0               | {-1}",
        "(x^4 - 1)/(x^2 + 1) = 0             | {-1, 1}",
        "1/(1/x) = 0                         | ∅",
        "1/(1/x) = 2                         | {2}",
        "(1/x)/(1/(x - 1)) = 0               | ∅",
        "x + (x^2 + 1)/(x^2 + 1) = 1 + x^3   | {-1, 0, 1}",
        "(x^2 + 1)*(1/(x^2 + 1)) = x^2 + 2   | ∅",
        "(x^5 - x - 1)/(x^5 - x - 1)^2 = 0   | ∅",
        "x/(x^2 + 1) = 1/(x^2 + 1)           | {1}",
        "x/(x^5 - x - 1) = 1/(x^5 - x - 1)   | {1}",
    })
    void aRootThatMakesADenominatorZeroIsThrownOut(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @Test
    void rootsNextToAZeroOfTheDenominatorAreKept() {
        // x - 1 is a cube root of 10^-12, so each root is 0.0001 from 1, where the denominator is 0
        final ComplexSolution solution = solve("1/(x - 1)^3 = 1000000000000");
        assertEquals(3, solution.roots().size());
        final ComplexNumber one = ComplexNumber.ONE;
        solution.roots().keySet().forEach(root -> assertEquals(1e-4, root.subtract(one).modulus(), 1e-7));
        assertEquals("{1000001/1000000}", solve("1/(x - 1) = 1000000").toString());
    }

    @Test
    void aRootWorkedOutNumericallySolvesTheEquation() {
        final ComplexSolution solution = solve("x^5 = x + 1/(x - 1)");
        assertEquals(6, solution.roots().size());
        solution.roots().keySet().forEach(x -> {
            ComplexNumber power = x;
            for (int i = 1; i < 5; i++) {
                power = power.multiply(x);
            }
            final ComplexNumber right = x.add(ComplexNumber.ONE.divide(x.subtract(ComplexNumber.ONE)));
            assertEquals(0, power.subtract(right).modulus(), 1e-10);
        });
    }

    @Test
    void aFractionOverZeroHasNoSolutionAndNoSteps() {
        for (final String text : List.of("1/(x - x) = 1", "1/(x - x) = 1/(x - x)")) {
            assertTrue(solve(text).isEmpty());
            assertEquals(List.of(), rules(text));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"x/x = 1", "1/(x - 1) = 1/(x - 1)", "x*(1/x) = 1"})
    void everyNumberButAZeroOfADenominatorIsNotSupported(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        assertTrue(assertThrows(UnsupportedOperationException.class, equation::solveComplex).getMessage()
                .contains("except where a denominator is 0"));
        assertThrows(UnsupportedOperationException.class, equation::solveComplexWithSteps);
    }

    @ParameterizedTest
    @ValueSource(strings = {"exp(x) = -1", "x = sqrt(x)", "ln(x)/x = 0", "1/ln(x) = 1", "x*sin(x) = 0", "x + abs(x) = 1"})
    void anythingThatIsNotAPolynomialIsNotSupported(final String text) {
        assertTrue(assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation(text).solveComplex())
                .getMessage().startsWith("Complex solutions are only found when both sides are made of polynomials"));
        assertThrows(UnsupportedOperationException.class, () -> Functions.solveComplexEquationWithSteps(text));
    }

    @Test
    void textThatIsNotAnEquationIsRejected() {
        assertThrows(ParseException.class, () -> Functions.solveComplexEquationWithSteps("x^2 + 1"));
        assertThrows(ParseException.class, () -> Functions.solveComplexEquationWithSteps("x^2 < 1"));
        assertThrows(NullPointerException.class, () -> Functions.solveComplexEquationWithSteps(null));
    }

    @Test
    void aPolynomialEquationHasTheStepsOfTheQuadraticFormula() {
        assertEquals(List.of("quadratic.coefficients", "quadratic.discriminant", "quadratic.complexFormula",
                "quadratic.imaginaryRoot", "quadratic.complexRoots"), rules("x^2 + 1 = 0"));
        assertEquals(List.of("equation.moveTermsLeft", "linear.addConstant", "linear.divide"), rules("2x = 3"));
        assertEquals(List.of("equation.moveTermsLeft", "equation.alwaysTrueComplex"), rules("x + 1 = 1 + x"));
        assertEquals(List.of(), rules("x^3 = 1"));
    }

    @Test
    void aProductOfSumsIsMultipliedOutFirst() {
        assertEquals(Step.of("equation.expand", "x^{2} + 2x + 1 = -4"),
                Functions.solveComplexEquationWithSteps("(x + 1)^2 = -4").steps().get(0));
        assertEquals("equation.moveTermsLeft", rules("(x + 1)^2 = -4").get(1));
    }

    @Test
    void aProductOfFunctionsIsMultipliedOutFirst() {
        final UnivariateFunction product = new CompositeFunction("p",
                List.of(Functions.parseUnivariate("x + 1"), Functions.parseUnivariate("x + 3")));
        final UnivariateFunction number = new ConstantFunction("c", -1.25);
        final Step expandLeft = Step.of("equation.expand", "x^{2} + 4x + 3 = -1.25");
        final Step expandRight = Step.of("equation.expand", "-1.25 = x^{2} + 4x + 3");
        final Solution<ComplexSolution> left = new GeneralEquation(product, number).solveComplexWithSteps();
        final Solution<ComplexSolution> right = new GeneralEquation(number, product).solveComplexWithSteps();
        assertEquals("{-2 - i/2, -2 + i/2}", left.result().toString());
        assertEquals(left.result(), right.result());
        assertEquals(expandLeft, left.steps().get(0));
        assertEquals(expandRight, right.steps().get(0));
    }

    @Test
    void aFractionHasAStepThatClearsTheDenominator() {
        final Solution<ComplexSolution> solved = Functions.solveComplexEquationWithSteps("1/x = -x");
        assertEquals(Step.of("fractionEquation.clearDenominator", "1 = -x^{2}"), solved.steps().get(0));
        assertEquals("quadratic.complexRoots", solved.steps().get(solved.steps().size() - 1).rule());
        assertEquals("fractionEquation.clearDenominator", rules("-x = 1/x").get(0));
    }

    @Test
    void excludedRootsAreShown() {
        final List<Step> steps = Functions.solveComplexEquationWithSteps("(x^3 + x)/(x^2 + 1) = 0").steps();
        assertEquals(List.of("fractionEquation.clearDenominator", "fractionEquation.excluded", "fractionEquation.excluded",
                "fractionEquation.solutions"), steps.stream().map(Step::rule).toList());
        assertEquals("x = -i \\Rightarrow x^{2} + 1 = 0", steps.get(1).latex());
        assertEquals("x = -i makes the denominator 0, where the fraction is undefined, so it is not a solution.",
                Explanations.of(steps.get(1)));
        assertEquals("x \\in \\{0\\}", steps.get(3).latex());
        final List<Step> none = Functions.solveComplexEquationWithSteps("1/(1/x) = 0").steps();
        assertEquals("x \\in \\varnothing", none.get(none.size() - 1).latex());
    }

    @Test
    void largeEquationsAreSolvedQuickly() {
        assertTimeout(Duration.ofSeconds(5), () -> {
            // the 60 roots of x^60 = 1, and those of x^60 = -1, none of them real
            assertEquals(60, Functions.parseEquation("(1/x)^60 = 1").solveComplex().roots().size());
            final ComplexSolution noneReal = Functions.parseEquation("1/x^60 = -1").solveComplex();
            assertEquals(60, noneReal.roots().size());
            assertTrue(noneReal.roots().keySet().stream().noneMatch(ComplexNumber::isReal));
            // 200 fractions with one denominator add up to 200/x
            assertEquals("{-10i√2, 10i√2}", Functions.parseEquation("1/x" + " + 1/x".repeat(199) + " = -x")
                    .solveComplex().toString());
        });
    }
}
