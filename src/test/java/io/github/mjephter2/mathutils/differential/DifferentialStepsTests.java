package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The steps that show how a differential equation is solved. */
class DifferentialStepsTests {

    private static List<Step> steps(final String equation) {
        return DifferentialEquation.parse(equation).solveWithSteps().steps();
    }

    private static List<Step> steps(final String equation, final String conditions) {
        return DifferentialEquation.parse(equation).solveWithSteps(InitialConditions.parse(conditions)).steps();
    }

    /** {@return each step as its rule, without "differential.", and its LaTeX} */
    private static List<String> written(final List<Step> steps) {
        return steps.stream().map(step -> step.rule().replace("differential.", "") + ": " + step.latex()).toList();
    }

    private static Step step(final List<Step> steps, final String rule) {
        return steps.stream().filter(step -> step.rule().equals("differential." + rule)).findFirst().orElseThrow();
    }

    @Test
    void twoRealRoots() {
        assertEquals(List.of(
                "standardForm: y'' + 3y' + 2y = 0",
                "characteristic: r^{2} + 3r + 2 = 0",
                "roots: r = -1, \\quad r = -2",
                "realRoots: e^{-x}, \\quad e^{-2x}",
                "general: y = C_{1} \\cdot e^{-x} + C_{2} \\cdot e^{-2x}"),
                written(steps("y'' + 3y' = -2y")));
    }

    @Test
    void anEquationInStandardFormIsNotRewritten() {
        assertEquals("differential.characteristic", steps("y'' + 3y' + 2y = 0").get(0).rule());
        assertEquals("differential.withoutRightSide", steps("y'' + 3y' + 2y = x").get(0).rule());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' - 2y' + y = 0    | r = 1\\ (\\times 2) | repeatedRoots        | e^{x}, \\quad x \\cdot e^{x}",
        "y'' = 0              | r = 0\\ (\\times 2) | repeatedRoots        | 1, \\quad x",
        "y'' + 4y = 0         | r = \\pm 2i         | complexRoots         | \\cos\\left(2x\\right), \\quad \\sin\\left(2x\\right)",
        "y'' + 2y' + 5y = 0   | r = -1 \\pm 2i      | complexRoots         | e^{-x} \\cdot \\cos\\left(2x\\right), \\quad e^{-x} \\cdot \\sin\\left(2x\\right)",
        "y'''' + 2y'' + y = 0 | r = \\pm i\\ (\\times 2) | repeatedComplexRoots | \\cos\\left(x\\right), \\quad x \\cdot \\cos\\left(x\\right), \\quad \\sin\\left(x\\right), \\quad x \\cdot \\sin\\left(x\\right)",
        "y' = 0               | r = 0               | realRoots            | 1",
    })
    void otherKindsOfRoots(final String equation, final String roots, final String rule, final String solutions) {
        final List<Step> steps = steps(equation);
        assertEquals(roots.replace("\\\\", "\\"), step(steps, "roots").latex());
        assertEquals(solutions.replace("\\\\", "\\"), step(steps, rule).latex());
    }

    @Test
    void differentKindsOfRootsEachHaveAStep() {
        assertEquals(List.of("characteristic", "roots", "realRoots", "repeatedRoots", "complexRoots", "general"),
                steps("y''''' - 4y'''' + 6y''' - 6y'' + 5y' - 2y = 0").stream()
                        .map(step -> step.rule().replace("differential.", "")).toList());
    }

    @Test
    void theCharacteristicEquationIsSolvedInSmallerSteps() {
        assertEquals("r = -\\frac{1}{3}", step(steps("y' + y/3 = 0"), "roots").substeps().get(0).latex());
        final List<Step> quadratic = step(steps("y'' + 3y' + 2y = 0"), "roots").substeps();
        assertEquals("r^{2} + 3r + 2 = 0", quadratic.get(0).latex());
        assertEquals("r = -2 \\text{ or } r = -1", quadratic.get(quadratic.size() - 1).latex());
    }

    @ParameterizedTest
    @ValueSource(strings = {"y''' + y = 0", "y'' + sqrt(2)y' - y = 0"})
    void aHigherDegreeOrASquareRootAmongTheCoefficientsHasNoSmallerSteps(final String equation) {
        assertTrue(step(steps(equation), "roots").substeps().isEmpty());
    }

    @Test
    void aRightSideIsFoundTermByTerm() {
        final List<Step> steps = steps("y'' - 2y' + y = x*e^x + cos(x)");
        assertEquals("y'' - 2y' + y = 0", step(steps, "withoutRightSide").latex());
        assertEquals("y_{h} = \\left(C_{1} + C_{2}x\\right) \\cdot e^{x}", step(steps, "general").latex());
        final Step particular = step(steps, "particular");
        assertEquals("y_{p} = \\frac{x^{3} \\cdot e^{x}}{6} - \\frac{\\sin\\left(x\\right)}{2}", particular.latex());
        assertEquals(List.of(
                "guessTimes: x \\cdot e^{x} \\ \\longrightarrow\\  \\left(Ax^{3} + Bx^{2}\\right) \\cdot e^{x}",
                "compare: \\begin{cases} 6A = 1 \\\\ 2B = 0 \\end{cases}",
                "unknowns: A = \\frac{1}{6}, \\quad B = 0",
                "part: \\frac{x^{3} \\cdot e^{x}}{6}",
                "guess: \\cos\\left(x\\right) \\ \\longrightarrow\\  A \\cdot \\cos\\left(x\\right) + B \\cdot \\sin\\left(x\\right)",
                "compare: \\begin{cases} -2B = 1 \\\\ 2A = 0 \\end{cases}",
                "unknowns: A = 0, \\quad B = -\\frac{1}{2}",
                "part: -\\frac{\\sin\\left(x\\right)}{2}"),
                written(particular.substeps()));
        assertEquals("y = \\left(C_{1} + C_{2}x\\right) \\cdot e^{x} + \\frac{x^{3} \\cdot e^{x}}{6} - \\frac{\\sin\\left(x\\right)}{2}",
                step(steps, "add").latex());
    }

    @Test
    void aGrowingWaveOnTheRightSide() {
        assertEquals(List.of(
                "guess: e^{2t} \\cdot \\sin\\left(t\\right) \\ \\longrightarrow\\  "
                        + "e^{2t} \\cdot \\left(A \\cdot \\cos\\left(t\\right) + B \\cdot \\sin\\left(t\\right)\\right)",
                "compare: \\begin{cases} 4A + 4B = 0 \\\\ -4A + 4B = 1 \\end{cases}",
                "unknowns: A = -\\frac{1}{8}, \\quad B = \\frac{1}{8}",
                "part: -\\frac{e^{2t} \\cdot \\cos\\left(t\\right)}{8} + \\frac{e^{2t} \\cdot \\sin\\left(t\\right)}{8}"),
                written(step(steps("f'' + f = e^(2t)*sin(t)"), "particular").substeps()));
    }

    @Test
    void anEquationThatAlreadyGivesTheUnknownIsNotSolvedAgain() {
        assertEquals(List.of("guess: 2 \\ \\longrightarrow\\  A", "compare: A = 2", "part: 2"),
                written(step(steps("y'' + y = 2"), "particular").substeps()));
    }

    @Test
    void aGuessWithManyUnknownsIsNotWrittenOut() {
        final List<Step> steps = step(steps("y' = x^9"), "particular").substeps();
        assertEquals(List.of("longPart: x^{9} \\ \\longrightarrow\\  \\frac{x^{10}}{10}"), written(steps));
        assertTrue(Explanations.of(steps.get(0)).contains("the 10 unknowns"));
        assertEquals(4, step(steps("y' = x^7"), "particular").substeps().size());
        assertEquals("differential.longPart",
                step(steps("y'' = x^4*cos(x)"), "particular").substeps().get(0).rule());
    }

    @Test
    void theUnknownsHaveNamesThatTheEquationDoesNotUse() {
        assertEquals("t \\ \\longrightarrow\\  Bt^{2} + Dt",
                step(steps("A'' + A' = t"), "particular").substeps().get(0).latex());
        assertEquals("A \\ \\longrightarrow\\  BA + D",
                step(steps("y' + y = A"), "particular").substeps().get(0).latex());
        // here the constant is A
        assertEquals("K \\ \\longrightarrow\\  BK + D",
                step(steps("C' + C = K"), "particular").substeps().get(0).latex());
        assertEquals("s^{2} + 1 = 0", step(steps("r'' + r = 0"), "characteristic").latex());
        assertEquals("s + 1 = 0", step(steps("y' + y = r"), "characteristic").latex());
    }

    @Test
    void theWordsUseTheNamesInTheEquation() {
        assertEquals("Each real root r gives the solution e^(rt).", Explanations.of(step(steps("y' + y = t"), "realRoots")));
        assertEquals("The form of these terms of the right side already solves the equation with 0 on the right side, "
                + "so multiply it by t^2. The coefficients are unknown.",
                Explanations.of(step(steps("y'' = t"), "particular").substeps().get(0)));
    }

    @Test
    void startingValues() {
        final List<String> steps = written(steps("y'' + 2y' + 5y = 0", "y(0) = 1, y'(0) = 0"));
        assertEquals(List.of(
                "startingValues: \\begin{cases} C_{1} = 1 \\\\ -C_{1} + 2C_{2} = 0 \\end{cases}",
                "constants: C_{1} = 1, \\quad C_{2} = \\frac{1}{2}",
                "solution: y = e^{-x} \\cdot \\cos\\left(2x\\right) + \\frac{e^{-x} \\cdot \\sin\\left(2x\\right)}{2}"),
                steps.subList(steps.size() - 3, steps.size()));
    }

    @Test
    void startingValuesAwayFromZero() {
        final List<Step> all = steps("y' + y = x", "y(1) = 2");
        assertEquals(List.of(
                "shift: y = C \\cdot e^{-\\left(x - 1\\right)} + x - 1",
                "startingValues: C = 2",
                "solution: y = 2e^{-\\left(x - 1\\right)} + x - 1"),
                written(all.subList(all.size() - 3, all.size())));
        assertTrue(Explanations.of(all.get(all.size() - 3)).startsWith("The solution has to start at x = 1."));
    }

    @Test
    void constantsWithNoExactForm() {
        for (final List<Step> steps : List.of(steps("y'' - 2y = 0", "y(0) = 1, y'(0) = sqrt(3)"),
                steps("y''' + y' + y = 0", "y(0) = 1, y'(0) = 0, y''(0) = 0"))) {
            assertTrue(step(steps, "decimalConstants").latex().matches("C_\\{1} = \\d\\.\\d+, .*"));
            assertFalse(steps.stream().anyMatch(step -> step.rule().equals("differential.startingValues")));
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' + y = sin(x)      | y(0) = 1, y'(0) = 2",
        "2y' = y'' - 3y + 5    | y(2) = 1, y'(2) = 1/2",
        "y''' + y' + y = 0     | y(0) = 1, y'(0) = 0, y''(0) = 0",
        "y' = x^2*e^x          | y(1) = 0",
    })
    void theResultIsTheOneWithoutSteps(final String text, final String values) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        final InitialConditions conditions = InitialConditions.parse(values);
        final Solution<DifferentialSolution> general = equation.solveWithSteps();
        assertEquals(equation.solve().toString(), general.result().toString());
        assertEquals(equation.solve().constants(), general.result().constants());
        final Solution<DifferentialSolution> one = equation.solveWithSteps(conditions);
        assertEquals(equation.solve(conditions).toString(), one.result().toString());
        // the last step shows the answer
        assertEquals(general.result().toLatex(), general.steps().get(general.steps().size() - 1).latex());
        assertEquals(one.result().toLatex(), one.steps().get(one.steps().size() - 1).latex());
    }

    @Test
    void theHighestOrderAndManyTermsOnTheRightSide() {
        final List<String> terms = new ArrayList<>();
        for (int i = 1; i <= 40; i++) {
            terms.add("x^2*sin(" + i + "x)");
        }
        final List<Step> steps = steps("y" + "'".repeat(10) + " - y = " + String.join(" + ", terms));
        assertEquals("r^{10} - 1 = 0", step(steps, "characteristic").latex());
        // four steps for each wave
        assertEquals(160, step(steps, "particular").substeps().size());
    }

    @Test
    void whatCannotBeSolvedHasNoSteps() {
        final DifferentialEquation product = DifferentialEquation.parse("y*y'' = 1");
        assertThrows(UnsupportedOperationException.class, product::solveWithSteps);
        final DifferentialEquation equation = DifferentialEquation.parse("y' = y");
        final InitialConditions other = InitialConditions.parse("f(0) = 1");
        assertThrows(IllegalArgumentException.class, () -> equation.solveWithSteps(other));
        final InitialConditions tooMany = InitialConditions.parse("y(0) = 1, y'(0) = 1");
        assertThrows(IllegalArgumentException.class, () -> equation.solveWithSteps(tooMany));
        assertThrows(NullPointerException.class, () -> equation.solveWithSteps(null));
    }
}
