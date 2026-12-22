package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for an absolute value equal to a number, |g(x)| = c, solved as g(x) = c or g(x) = -c.
 */
class AbsoluteValueEquationTests {

    private static String solved(final String text) {
        return Functions.parseEquation(text).solve().toString();
    }

    private static List<String> rules(final List<Step> steps) {
        return steps.stream().map(Step::rule).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "abs(x - 3) = 2; {1, 5}",
            "2 = abs(x - 3); {1, 5}",
            "abs(x) = 0; {0}",
            "abs(x^2 - 4) = 0; {-2, 2}",
            "abs(2x + 1) = -1; ∅",
            "abs(x) - 2 = 0; {-2, 2}",
            "2abs(x - 1) + 1 = 5; {-1, 3}",
            "abs(x^2 - 2) = 1; {-√3, -1, 1, √3}",
            "abs(x^2 - x) = 3; {(1 - √13)/2, (1 + √13)/2}",
            "abs(x^2 + 1) = 1; {0 (×2)}",
            "abs(3x) = 1; {-1/3, 1/3}",
            "abs(ln(x)) = 1; {e^(-1), e}",
            "abs(sqrt(x) - 2) = 1; {1, 9}"})
    void anAbsoluteValueEqualToANumberIsSolvedAsTwoCases(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @Test
    void casesWithDecimalSolutionsStayDecimal() {
        final EquationSolution solution = Functions.parseEquation("abs(x^3 + x) = 1").solve();
        assertEquals(2, solution.roots().size());
        solution.roots().keySet().forEach(x -> assertEquals(1, Math.abs(x * x * x + x), 1e-9));
    }

    @Test
    void aCaseThatCannotBeSolvedIsReported() {
        assertThrows(UnsupportedOperationException.class, () -> solved("abs(sin(x^2)) = 1"));
    }

    @Test
    void onlyAnAbsoluteValueAgainstANumberIsThisKindOfEquation() {
        final UnivariateFunction absolute = Functions.parseUnivariate("abs(x)");
        assertTrue(AbsoluteValueEquation.of(absolute, new ConstantFunction("c", 2), "x").isPresent());
        assertTrue(AbsoluteValueEquation.of(new ConstantFunction("c", 2), absolute, "x").isPresent());
        assertTrue(AbsoluteValueEquation.of(absolute, Functions.parseUnivariate("x"), "x").isEmpty());
        assertTrue(AbsoluteValueEquation.of(Functions.parseUnivariate("x"), absolute, "x").isEmpty());
        assertTrue(AbsoluteValueEquation.of(Functions.parseUnivariate("x"), new ConstantFunction("c", 2), "x").isEmpty());
    }

    @Test
    void stepsSplitIntoTwoCasesAndSolveEach() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("abs(x - 3) = 2");
        assertEquals("{1, 5}", solution.result().toString());
        assertEquals(List.of("absoluteValue.split", "absoluteValue.case", "absoluteValue.case", "absoluteValue.solutions"),
                rules(solution.steps()));
        assertEquals("x - 3 = 2 \\quad \\text{or} \\quad x - 3 = -2", solution.steps().get(0).latex());
        assertEquals("2", solution.steps().get(0).values().get("number"));
        assertEquals("x - 3 = 2: \\quad x \\in \\{5\\}", solution.steps().get(1).latex());
        assertEquals("x - 3 = -2: \\quad x \\in \\{1\\}", solution.steps().get(2).latex());
        assertTrue(rules(solution.steps().get(1).substeps()).contains("linear.addConstant"));
        assertEquals("x \\in \\{1, 5\\}", solution.steps().get(3).latex());
    }

    @Test
    void stepsForZeroAndANegativeNumber() {
        final Solution<EquationSolution> zero = Functions.solveEquationWithSteps("abs(x^2 - 4) = 0");
        assertEquals(List.of("absoluteValue.zero", "absoluteValue.case", "absoluteValue.solutions"), rules(zero.steps()));
        assertEquals("x^{2} - 4 = 0", zero.steps().get(0).latex());
        final Solution<EquationSolution> negative = Functions.solveEquationWithSteps("abs(2x + 1) = -1");
        assertEquals(List.of("absoluteValue.negative"), rules(negative.steps()));
        assertEquals("\\left|2x + 1\\right| \\geq 0 > -1", negative.steps().get(0).latex());
        assertEquals("-1", negative.steps().get(0).values().get("number"));
        assertTrue(negative.result().isEmpty());
    }

    @Test
    void stepsAfterMovingNumbersAwayFromTheAbsoluteValue() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("2abs(x - 1) + 1 = 5");
        assertEquals("equation.isolate", solution.steps().get(0).rule());
        assertEquals("\\left|x - 1\\right| = 2", solution.steps().get(0).latex());
        assertEquals("absoluteValue.split", solution.steps().get(1).rule());
    }

    @Test
    void highDegreeCasesAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("{-1, 1}", solved("abs(x^100 - 1) = 0"));
            assertEquals("{-1, 1}", solved("abs(x^1000) = 1"));
        });
    }
}
