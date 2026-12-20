package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Functions#solveEquationWithSteps(String)}.
 */
class EquationStepsParsingTests {

    private static List<String> rules(final String text) {
        return Functions.solveEquationWithSteps(text).steps().stream().map(Step::rule).toList();
    }

    @Test
    void aProductOfSumsIsMultipliedOutFirst() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("(x - 1)(x + 3) = 0");
        assertEquals(Step.of("equation.expand", "x^{2} + 2x - 3 = 0"), solution.steps().get(0));
        assertEquals("Multiply out the products, so each side is a sum of terms.",
                Explanations.of(solution.steps().get(0)));
        assertEquals(List.of("equation.expand", "quadratic.coefficients", "quadratic.discriminant",
                "quadratic.formula", "quadratic.simplifyRoot", "quadratic.roots"), rules("(x - 1)(x + 3) = 0"));
        assertEquals(Functions.parseEquation("(x - 1)(x + 3) = 0").solve(), solution.result());
    }

    @Test
    void aNumberTimesASumIsMultipliedOut() {
        assertEquals(Step.of("equation.expand", "2x - 6 = 4"), Functions.solveEquationWithSteps("2(x - 3) = 4")
                .steps().get(0));
        assertEquals(List.of("equation.expand", "equation.moveTermsLeft", "linear.addConstant", "linear.divide"),
                rules("2(x - 3) = 4"));
    }

    @Test
    void aSumTimesANegatedSumIsMultipliedOut() {
        assertEquals("equation.expand", rules("x * -(x + 1) = 0").get(0));
    }

    @Test
    void aPowerOfASumOnTheRightIsMultipliedOut() {
        assertEquals(Step.of("equation.expand", "9 = x^{2} + 2x + 1"),
                Functions.solveEquationWithSteps("9 = (x + 1)^2").steps().get(0));
    }

    @Test
    void aProductInsideASumIsFound() {
        assertEquals("equation.expand", rules("x(x + 1) + 2 = 8").get(0));
    }

    @Test
    void aHigherDegreeProductOnlyRecordsTheExpandStep() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("(x - 1)(x - 2)(x - 3) = 0");
        assertEquals(List.of(Step.of("equation.expand", "x^{3} - 6x^{2} + 11x - 6 = 0")), solution.steps());
        assertEquals(3, solution.result().roots().size());
    }

    @Test
    void productsAreFoundAnywhereInASide() {
        assertEquals("equation.expand", rules("x + 2(x + 1) = 5").get(0));
        assertEquals("equation.expand", rules("-(x(x + 1)) = 0").get(0));
        assertEquals("equation.expand", rules("2(1 + x) = 4").get(0));
        assertEquals("equation.expand", rules("3(2 - (-x)) = 0").get(0));
        assertEquals("equation.expand", rules("2(ln(3) + x) = 4").get(0));
    }

    @Test
    void anExpandedEquationHasNoExpandStep() {
        assertEquals(List.of("equation.moveTermsLeft", "linear.addConstant", "linear.divide"), rules("2x + 1 = 7"));
        assertEquals("quadratic.coefficients", rules("x^2 + 2x - 3 = 0").get(0));
        // A number times a variable, a power of a variable, and a sum of numbers need no multiplying out
        assertEquals("equation.moveTermsLeft", rules("3x^2 * 2 = (1 + 2)").get(0));
        assertEquals("equation.moveTermsLeft", rules("2(3 + 4) = x").get(0));
    }

    @Test
    void sidesThatAreNotPolynomialsGetTheirSolversSteps() {
        assertEquals("sqrtEquation.square", rules("sqrt((x - 1)(x + 2)) = x").get(0));
        assertEquals("sqrtEquation.square", rules("x = sqrt((x - 1)(x + 2))").get(0));
        assertEquals("logEquation.undoLog", rules("log((x + 1)(x + 1)) = 2").get(0));
        assertEquals("logEquation.undoLog", rules("ln(x) = 2(1 + ln(3))").get(0));
    }

    @Test
    void parseAndSolveErrorsAreThrown() {
        assertThrows(NullPointerException.class, () -> Functions.solveEquationWithSteps(null));
        assertThrows(ParseException.class, () -> Functions.solveEquationWithSteps("x < 1"));
        assertThrows(UnsupportedOperationException.class, () -> Functions.solveEquationWithSteps("(t + 1) t = sin(t)"));
    }

    @Test
    void theRootsOf10000ProductsMatchTheAnswer() {
        for (int r = -50; r < 50; r++) {
            for (int k = 1; k <= 100; k++) {
                final int s = r + k;
                final Solution<EquationSolution> solution =
                        Functions.solveEquationWithSteps("(x - (" + r + "))(x - (" + s + ")) = 0");
                final List<Step> steps = solution.steps();
                assertEquals("equation.expand", steps.get(0).rule(), "r = " + r + ", s = " + s);
                final Step roots = steps.get(steps.size() - 1);
                assertEquals("quadratic.roots", roots.rule());
                final List<String> answer = solution.result().roots().keySet().stream().map(Latex::number).toList();
                assertEquals(2, answer.size());
                assertTrue(answer.contains(roots.values().get("x₁")) && answer.contains(roots.values().get("x₂")));
            }
        }
    }
}
