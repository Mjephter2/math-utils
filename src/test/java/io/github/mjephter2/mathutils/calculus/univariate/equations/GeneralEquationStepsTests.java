package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link GeneralEquation#solveWithSteps()}.
 */
class GeneralEquationStepsTests {

    private static Solution<EquationSolution> solve(final String text) {
        return Functions.parseEquation(text).solveWithSteps();
    }

    private static List<String> rules(final String text) {
        return solve(text).steps().stream().map(Step::rule).toList();
    }

    @Test
    void aSideThatIsAProductIsMultipliedOutBeforeItIsSolved() {
        // (x - 1)(x + 3) = 0, with the left side built as a product of two polynomials
        final CompositeFunction product = new CompositeFunction("f",
                List.of(polynomial(1, -1), polynomial(1, 3)));
        final Solution<EquationSolution> solution = GeneralEquation.builder()
                .leftSide(product).rightSide(polynomial(0)).build().solveWithSteps();
        assertEquals(Step.of("equation.expand", "x^{2} + 2x - 3 = 0"), solution.steps().get(0));
        assertEquals("Multiply out the products, so each side is a sum of terms.",
                Explanations.of(solution.steps().get(0)));
        assertEquals(List.of("equation.expand", "quadratic.coefficients", "quadratic.discriminant",
                "quadratic.formula", "quadratic.simplifyRoot", "quadratic.roots"),
                solution.steps().stream().map(Step::rule).toList());
        assertEquals(List.of(-3.0, 1.0), List.copyOf(solution.result().roots().keySet()));
    }

    @Test
    void aProductOnTheRightIsMultipliedOutToo() {
        // 5 = (x + 1)(x - 1)
        final CompositeFunction product = new CompositeFunction("f",
                List.of(polynomial(1, 1), polynomial(1, -1)));
        final List<Step> steps = GeneralEquation.builder()
                .leftSide(polynomial(5)).rightSide(product).build().solveWithSteps().steps();
        assertEquals(Step.of("equation.expand", "5 = x^{2} - 1"), steps.get(0));
        assertEquals("equation.moveTermsLeft", steps.get(1).rule());
    }

    @Test
    void aHigherDegreeEquationHasNoSolverSteps() {
        final Solution<EquationSolution> solution = solve("x^3 - 6x^2 + 11x - 6 = 0");
        assertEquals(List.of(), solution.steps());
        assertEquals(3, solution.result().roots().size());
    }

    @Test
    void polynomialsWithoutProductsHaveNoExpandStep() {
        final Solution<EquationSolution> solution = solve("2x + 1 = 7");
        assertEquals(List.of("equation.moveTermsLeft", "linear.addConstant", "linear.divide"), rules("2x + 1 = 7"));
        assertEquals(List.of(3.0), List.copyOf(solution.result().roots().keySet()));
        assertEquals("quadratic.coefficients", rules("x^2 - 4 = 0").get(0));
    }

    @Test
    void logarithmAndSquareRootEquationsUseTheirOwnSteps() {
        final GeneralEquation log = Functions.parseEquation("ln(x - 5) = ln(2x - 7)");
        assertEquals(LogEquation.builder().leftSide((LogFunction) log.getLeftSide()).rightSide(log.getRightSide())
                .build().solveWithSteps(), log.solveWithSteps());
        assertEquals("logEquation.undoLog", rules("2 = log(x - 1)").get(0));
        assertEquals("sqrtEquation.square", rules("sqrt(x + 2) = x").get(0));
        assertEquals("sqrtEquation.square", rules("x = sqrt(x + 2)").get(0));
    }

    @Test
    void equalPolynomialSidesAreAlwaysTrue() {
        final Solution<EquationSolution> solution = solve("x = x");
        assertEquals(List.of("equation.moveTermsLeft", "equation.alwaysTrue"),
                solution.steps().stream().map(Step::rule).toList());
        assertEquals(Functions.parseEquation("x = x").solve(), solution.result());
    }

    @Test
    void otherEqualSidesHaveNoSteps() {
        final Solution<EquationSolution> solution = solve("sin(x) = sin(x)");
        assertEquals(List.of(), solution.steps());
        assertEquals(Functions.parseEquation("sin(x) = sin(x)").solve(), solution.result());
    }

    @Test
    void twoDifferentConstantsHaveNoSolution() {
        final Solution<EquationSolution> solution = GeneralEquation.builder()
                .leftSide(ConstantFunction.builder().funcName("a").value(2).build())
                .rightSide(ConstantFunction.builder().funcName("b").value(3).build()).build().solveWithSteps();
        assertEquals(List.of("equation.moveTermsLeft", "equation.neverTrue"),
                solution.steps().stream().map(Step::rule).toList());
        assertEquals(0, solution.result().roots().size());
    }

    @Test
    void anUnsupportedEquationIsTurnedAway() {
        assertThrows(UnsupportedOperationException.class, () -> solve("t^2 = sin(t)"));
    }
}
