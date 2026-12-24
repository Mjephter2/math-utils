package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class LaplaceSolverTests {

    private static Solution<DifferentialSolution> solve(final String equation, final String conditions) {
        return DifferentialEquation.parse(equation).solveWithLaplaceTransform(InitialConditions.parse(conditions));
    }

    private static List<String> written(final List<Step> steps) {
        return steps.stream().map(step -> step.rule().replace("laplace.", "") + ": " + step.latex()).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = y              | y(0) = 3                         | y = 3*e^x",
        "y' = y              | y(0) = 0                         | y = 0",
        "2y' = -y            | y(0) = -2                        | y = -2*e^(-(x/2))",
        "y'' + 3y' + 2y = 0  | y(0) = 1, y'(0) = 2              | y = 4*e^(-x) - 3*e^(-2*x)",
        "y'' + y = sin(t)    | y(0) = 0, y'(0) = -1             | y = -(t*cos(t)/2) - sin(t)/2",
        "x'' + 4x = 0        | x(0) = 1, x'(0) = 2              | x = cos(2*t) + sin(2*t)",
        "a'' = 4             | a(0) = sqrt(2), a'(0) = 1        | a = 2*x^2 + x + sqrt(2)",
        "y''' + y' = e^x     | y(0) = 1/2, y'(0) = 0, y''(0) = 1| y = e^x/2 + 1/2 - cos(x)/2 - sin(x)/2",
        "s' = sin(t)         | s(0) = 0                         | s = 1 - cos(t)",
        "s' = p              | s(0) = 1                         | s = p^2/2 + 1",
        "f' = Y              | f(0) = 0                         | f = Y^2/2"})
    void findsTheSolution(final String equation, final String conditions, final String solution) {
        assertEquals(solution, solve(equation, conditions).result().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' - 2y = x*e^x               | y(0) = 1, y'(0) = -1",
        "y'' + 2y' + 5y = e^(-x)*sin(2x)| y(0) = 0, y'(0) = 1/3",
        "3y'' - y' = cos(x)^2           | y(0) = 2, y'(0) = 0",
        "y'''' - y = x^3                | y(0) = 1, y'(0) = 0, y''(0) = -2, y'''(0) = 5",
        "y'''' + 2y'' + y = cos(x)      | y(0) = 0, y'(0) = 0, y''(0) = 0, y'''(0) = 0",
        "y'' + sqrt(2)*y' = 1           | y(0) = 0, y'(0) = sqrt(2)"})
    void agreesWithTheCharacteristicEquation(final String equation, final String conditions) {
        final DifferentialSolution expected = DifferentialEquation.parse(equation)
                .solve(InitialConditions.parse(conditions));
        final DifferentialSolution solution = solve(equation, conditions).result();
        for (final double x : new double[] {-1.5, 0, 0.7, 2}) {
            final Map<Variable, Double> point = Map.of(new Variable("x"), x);
            assertEquals(expected.function().evaluate(point), solution.function().evaluate(point), 1e-9, solution::toString);
        }
    }

    @Test
    void solvesAnEquationOfALargeOrderQuickly() {
        final String conditions = IntStream.range(0, 10).mapToObj(i -> "y" + "'".repeat(i) + "(0) = " + i)
                .collect(joining(", "));
        final DifferentialSolution solution = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> solve("y'''''''''' = x^10*e^x", conditions).result());
        assertEquals(0, solution.function().evaluate(Map.of(new Variable("x"), 0.0)), 1e-3);
    }

    @Test
    void stepsTurnTheEquationIntoOneWithoutDerivativesAndBack() {
        final List<Step> steps = solve("y'' + 3y' = -2y", "y(0) = 1, y'(0) = 2").steps();
        assertEquals(List.of(
                "differential.standardForm: y'' + 3y' + 2y = 0",
                "derivative: \\mathcal{L}\\left\\{y''\\right\\} = s^{2}Y - s \\cdot y\\left(0\\right) - y'\\left(0\\right) "
                        + "= s^{2}Y - s - 2",
                "derivative: \\mathcal{L}\\left\\{y'\\right\\} = sY - y\\left(0\\right) = sY - 1",
                "bothSides: s^{2}Y - s - 2 + 3 \\cdot \\left(sY - 1\\right) + 2Y = 0",
                "collect: \\left(s^{2} + 3s + 2\\right) \\cdot Y = s + 5",
                "solveFor: Y = \\frac{s + 5}{\\left(s + 1\\right) \\cdot \\left(s + 2\\right)}",
                "back: y = \\mathcal{L}^{-1}\\left\\{\\frac{s + 5}{\\left(s + 1\\right) \\cdot \\left(s + 2\\right)}\\right\\} "
                        + "= 4e^{-x} - 3e^{-2x}"), written(steps));
        assertEquals(List.of("guess", "compare", "unknowns", "split", "inverseShiftedPower", "inverseShiftedPower",
                "inverseAdd"), steps.get(6).substeps().stream().map(step -> step.rule().replace("laplace.", "")).toList());
        assertEquals("Take the transform of the derivative. Y stands for the transform of y, and the starting values come in "
                + "here.", Explanations.of(steps.get(1)));
    }

    @Test
    void stepsTransformTheRightSide() {
        final List<Step> steps = solve("y'' + y = 1 - t", "y(0) = 0, y'(0) = -1").steps();
        assertEquals(List.of(
                "derivative: \\mathcal{L}\\left\\{y''\\right\\} = s^{2}Y - s \\cdot y\\left(0\\right) - y'\\left(0\\right) "
                        + "= s^{2}Y + 1",
                "rightSide: \\mathcal{L}\\left\\{1 - t\\right\\} = \\frac{1}{s} - \\frac{1}{s^{2}}",
                "bothSides: s^{2}Y + 1 + Y = \\frac{1}{s} - \\frac{1}{s^{2}}",
                "collect: \\left(s^{2} + 1\\right) \\cdot Y = \\frac{1}{s} - \\frac{1}{s^{2}} - 1"),
                written(steps).subList(0, 4));
        assertEquals(List.of("laplace.constant", "laplace.power", "laplace.add"),
                steps.get(1).substeps().stream().map(Step::rule).toList());
    }

    @Test
    void stepsLeaveOutWhatChangesNothing() {
        assertEquals(List.of(
                "derivative: \\mathcal{L}\\left\\{y'\\right\\} = sY - y\\left(0\\right) = sY",
                "rightSide: \\mathcal{L}\\left\\{2\\right\\} = \\frac{2}{s}",
                "bothSides: sY = \\frac{2}{s}",
                "solveFor: Y = \\frac{2}{s^{2}}",
                "back: y = \\mathcal{L}^{-1}\\left\\{\\frac{2}{s^{2}}\\right\\} = 2x"), written(solve("y' = 2", "y(0) = 0").steps()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "f' = F     | f(0) = 0 | Y = \\frac{1}{s^{3}}",
        "Y' = 1     | Y(0) = 0 | X = \\frac{1}{s^{2}}",
        "a' = 1     | a(0) = 0 | Y = \\frac{1}{s^{2}}"})
    void stepsNameTheTransformWithALetterThatIsFree(final String equation, final String conditions, final String solved) {
        assertEquals("solveFor: " + solved, written(solve(equation, conditions).steps()).get(3));
    }

    @Test
    void stepsNameUnknownNumbersWithLettersThatAreFree() {
        final List<Step> steps = solve("y' + y = A", "y(0) = 1").steps();
        assertEquals("laplace.unknowns", steps.get(5).substeps().get(2).rule());
        assertEquals("B = 1, \\quad C = -1, \\quad D = 2", steps.get(5).substeps().get(2).latex());
    }

    @Test
    void stepsWriteAFractionWithWholeNumbersAboveTheLine() {
        final List<String> steps = written(solve("2y' + y = -t", "y(0) = 0").steps());
        assertEquals("solveFor: Y = -\\frac{1}{2s^{2} \\cdot \\left(s + \\frac{1}{2}\\right)}", steps.get(4));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y'' = y^2            | The Laplace transform only solves linear equations whose coefficients are fractions or square "
                + "roots: y'' = y^2",
        "y'' + x*y = 0        | The Laplace transform only solves linear equations whose coefficients are fractions or square "
                + "roots: y'' + x*y = 0",
        "y'' = tan(x)         | The terms without y can only be sums and products of powers of x, e^(kx), sin(kx) and cos(kx), "
                + "with fractions or a square root as numbers: y'' = tan(x)",
        "y'' + y' = y'''' + y'''' - 2y'''' + sqrt(2)*e^(sqrt(3)*x) | A number in this equation or its solution has no exact "
                + "form: y'' + y' = y'''' + y'''' - 2y'''' + sqrt(2)*e^(sqrt(3)*x)",
        "y'' + sqrt(2)*y = 0  | The transform of the solution has no partial fractions with fractions or square roots as "
                + "numbers: y'' + sqrt(2)*y = 0"})
    void refusesOtherEquations(final String equation, final String message) {
        assertEquals(message, assertThrows(UnsupportedOperationException.class,
                () -> solve(equation, "y(0) = 0, y'(0) = 1")).getMessage());
    }

    @Test
    void refusesStartingValuesThatDoNotFit() {
        assertEquals("The Laplace transform needs the starting values at 0, not at 1",
                assertThrows(IllegalArgumentException.class, () -> solve("y' = y", "y(1) = 2")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> solve("y' = y", "y(0) = 2, y'(0) = 2"));
        assertThrows(NullPointerException.class,
                () -> DifferentialEquation.parse("y' = y").solveWithLaplaceTransform(null));
    }
}
