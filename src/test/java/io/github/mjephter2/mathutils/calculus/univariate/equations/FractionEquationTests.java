package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the real solutions, and their steps, of equations made of sums, products and quotients
 * of polynomials.
 */
class FractionEquationTests {

    private static Solution<EquationSolution> steps(final String text) {
        final Solution<EquationSolution> solved = Functions.parseEquation(text).solveWithSteps();
        solved.steps().forEach(step -> assertFalse(Explanations.of(step).isBlank()));
        return solved;
    }

    private static EquationSolution solve(final String text) {
        final EquationSolution solution = Functions.parseEquation(text).solve();
        assertEquals(solution, steps(text).result(), "the steps end with the same answer");
        return solution;
    }

    private static List<String> rules(final String text) {
        return steps(text).steps().stream().map(Step::rule).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        // sums of fractions
        "2/x + 3/(x + 1) = 1                 | {2 - √6, 2 + √6}",
        "x + 1/x = 3                         | {(3 - √5)/2, (3 + √5)/2}",
        "3 = x + 1/x                         | {(3 - √5)/2, (3 + √5)/2}",
        "1/x + 1/(x - 1) = 0                 | {1/2}",
        "0 = 1/x - 1/x^2                     | {1}",
        "1/x + 1/x^2 = 2                     | {-1/2, 1}",
        "1/x^2 + 1/x = 2                     | {-1/2, 1}",
        "x + 1/x = 0                         | ∅",
        // a fraction on both sides
        "1/x = 1/(x + 1)                     | ∅",
        "1/x = 4/(x + 3)                     | {1}",
        "x/2 = 2/x                           | {-2, 2}",
        "1/(2x) = 1/(3x^2)                   | {2/3}",
        // fractions inside fractions, and powers of them
        "1/x/x = 4                           | {-1/2, 1/2}",
        "1/x/x = -1                          | ∅",
        "1/(1 + 1/x) = 2                     | {-2}",
        "1 + 2/(1 + 1/x) = 0                 | {-1/3}",
        "(1/x)^2 = 4                         | {-1/2, 1/2}",
        "(x + 1/x)^2 = 4                     | {-1 (×2), 1 (×2)}",
    })
    void everyMixOfFractionsIsSolvedExactly(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x/(x - 1) = 1/(x - 1)                               | ∅",
        "x^2/(x - 1) = 1/(x - 1)                             | {-1}",
        "1/(1/x) = 0                                         | ∅",
        "x/(x^5 - x - 1) = 1/(x^5 - x - 1)                   | {1}",
        "(x^6 - x^2 - x)/(x^5 - x - 1) + 1/x = 1/x           | ∅",
        // the numerator's fraction is undefined at (1 ± √5)/2, where -2x² + 2x + 2 is 0
        "(x^2 - x - 1)*(x + 1)/(1/(-2x^2 + 2x + 2)) = 0      | {-1}",
        "((x^2 - x - 1)/(x + 3)*(x + 1))/(1/(x^2 - x - 1)) = 0 | {-1}",
    })
    void aRootThatMakesADenominatorZeroIsThrownOut(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1/(x - 1) - 1/(x + 1) = 2/(x^2 - 1) | (-∞, -1) ∪ (-1, 1) ∪ (1, ∞)",
        "2/x - 1/x = 1/x                     | (-∞, 0) ∪ (0, ∞)",
        "1/(1/x) = x                         | (-∞, 0) ∪ (0, ∞)",
        "1/(x^2 + 1) + 1/(x^2 + 1) = 2/(x^2 + 1) | (-∞, ∞)",
    })
    void anIdentityHoldsWhereNoDenominatorIsZero(final String text, final String answer) {
        assertEquals(answer, solve(text).toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"1/(x - x) = 1", "1/x + 1/(x - x) = 2", "1/(x - x) + 1/x = 2"})
    void aFractionOverZeroHasNoSolutionAndNoSteps(final String text) {
        assertTrue(solve(text).isEmpty());
        assertEquals(List.of(), rules(text));
    }

    @Test
    void rootsNextToAZeroOfADenominatorAreKept() {
        assertEquals("{1000001/1000000}", solve("1/(x - 1) = 1000000").toString());
        // x² = 10^-13, so each root is about 3·10^-7 from 0, where the denominator is 0
        assertEquals(2, solve("1/x^2 = 10000000000000").roots().size());
    }

    @Test
    void aRootWithNoExactFormSolvesTheEquation() {
        final EquationSolution solution = solve("1/(x^2 - 2) + x = 1");
        assertEquals(1, solution.roots().size());
        final double x = solution.roots().keySet().iterator().next();
        assertEquals(1, 1 / (x * x - 2) + x, 1e-10);
        assertTrue(solution.exactValues().isEmpty());
    }

    @Test
    void theStepsClearEveryDenominatorAtOnce() {
        final Solution<EquationSolution> solved = steps("2/x + 3/(x + 1) = 1");
        assertEquals(Step.of("fractionEquation.clearDenominators", "5x + 2 = x^{2} + x"), solved.steps().get(0));
        assertEquals("quadratic.roots", solved.steps().get(solved.steps().size() - 1).rule());
    }

    @Test
    void theLargerDenominatorIsEnoughWhenTheOtherDividesIt() {
        assertEquals("x + 1 = 2x^{2}", steps("1/x + 1/x^2 = 2").steps().get(0).latex());
        assertEquals("x + 1 = 3", steps("1/(x - 1) = 3/(x^2 - 1)").steps().get(0).latex());
        assertEquals("3 = x + 1", steps("3/(x^2 - 1) = 1/(x - 1)").steps().get(0).latex());
    }

    @Test
    void oneDenominatorHasItsOwnWording() {
        assertEquals("fractionEquation.clearDenominator", rules("x + 1/x = 3").get(0));
        assertTrue(Explanations.of(steps("x + 1/x = 3").steps().get(0)).startsWith("Multiply both sides by the denominator"));
        assertTrue(Explanations.of(steps("1/x = 4/(x + 3)").steps().get(0))
                .startsWith("Multiply both sides by a common denominator"));
    }

    @Test
    void excludedRootsAndTheRestAreShown() {
        final List<Step> steps = steps("x^2/(x - 1) = 1/(x - 1)").steps();
        assertEquals("x = 1 \\Rightarrow x - 1 = 0", steps.get(steps.size() - 2).latex());
        assertEquals(Step.of("fractionEquation.solutions", "x \\in \\{-1\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void anIdentityEndsWithWhereItHolds() {
        final List<Step> steps = steps("2/x - 1/x = 1/x").steps();
        assertEquals(Step.of("fractionEquation.solutions", "x \\in (-\\infty, 0) \\cup (0, \\infty)"),
                steps.get(steps.size() - 1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1/x + sin(x) = 1", "1/x = sin(x)", "sin(x)/x = 1", "1 = sin(x)/x", "x/ln(x) = 1/x", "x/ln(x) = 0"})
    void fractionsOfOtherFunctionsAreNotSupported(final String text) {
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation(text).solve());
    }

    @Test
    void largeEquationsAreSolvedQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            // 300 fractions with one denominator add up to 300/x
            assertEquals("{-10√3, 10√3}", solve("1/x" + " + 1/x".repeat(299) + " = x").toString());
            // 1/x + 1/x² + .. + 1/x^60 = 60 at 1
            final String powers = IntStream.rangeClosed(1, 60).mapToObj(k -> "1/x^" + k).collect(Collectors.joining(" + "));
            assertEquals(1, solve(powers + " = 60").exactValues().get(1.0).doubleValue());
            // 1/(x - 1) + .. + 1/(x - 8) has one zero between each two neighbouring poles
            final String poles = IntStream.rangeClosed(1, 8).mapToObj(k -> "1/(x - " + k + ")").collect(Collectors.joining(" + "));
            assertEquals(7, solve(poles + " = 0").roots().size());
        });
    }
}
