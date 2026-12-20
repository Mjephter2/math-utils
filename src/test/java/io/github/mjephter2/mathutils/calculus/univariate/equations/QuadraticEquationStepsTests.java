package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link QuadraticEquation#solveWithSteps()}.
 */
class QuadraticEquationStepsTests {

    private static Solution<EquationSolution> steps(final PolynomialFunction left, final PolynomialFunction right) {
        return new QuadraticEquation(left, right).solveWithSteps();
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    @Test
    void twoRealRoots() {
        final Solution<EquationSolution> solution = steps(polynomial(2, 3, -2), polynomial(0));
        assertEquals(List.of(
                Step.of("quadratic.coefficients", "2x^{2} + 3x - 2 = 0", values("a", "2", "b", "3", "c", "-2")),
                Step.of("quadratic.discriminant",
                        "\\Delta = b^{2} - 4ac = 3^{2} - 4 \\cdot 2 \\cdot \\left(-2\\right) = 25", values("Δ", "25")),
                Step.of("quadratic.formula", "x = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{-3 \\pm \\sqrt{25}}{4}"),
                Step.of("quadratic.simplifyRoot", "\\sqrt{25} = 5"),
                Step.of("quadratic.roots", "x = -2 \\text{ or } x = \\frac{1}{2}", values("x₁", "-2", "x₂", "1/2"))),
                solution.steps());
        assertEquals(EquationSolution.ofRoots(Map.of(0.5, 1, -2.0, 1)), solution.result());
    }

    @Test
    void theValuesKeepTheirOrder() {
        final Step coefficients = steps(polynomial(2, 3, -2), polynomial(0)).steps().get(0);
        assertEquals(List.of("a", "b", "c"), new ArrayList<>(coefficients.values().keySet()));
    }

    @Test
    void aDoubleRootAfterMovingTerms() {
        final Solution<EquationSolution> solution = steps(polynomial(1, 0, 1), polynomial(2, 0));
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "x^{2} - 2x + 1 = 0"),
                Step.of("quadratic.coefficients", "x^{2} - 2x + 1 = 0", values("a", "1", "b", "-2", "c", "1")),
                Step.of("quadratic.discriminant",
                        "\\Delta = b^{2} - 4ac = \\left(-2\\right)^{2} - 4 \\cdot 1 \\cdot 1 = 0", values("Δ", "0")),
                Step.of("quadratic.doubleRoot", "x = \\frac{-b}{2a} = \\frac{2}{2} = 1")), solution.steps());
        assertEquals(EquationSolution.ofRoots(Map.of(1.0, 2)), solution.result());
    }

    @Test
    void noRealRoots() {
        final Solution<EquationSolution> solution = steps(polynomial(1, 0, 1), polynomial(0));
        assertEquals(List.of(
                Step.of("quadratic.coefficients", "x^{2} + 1 = 0", values("a", "1", "b", "0", "c", "1")),
                Step.of("quadratic.discriminant", "\\Delta = b^{2} - 4ac = 0^{2} - 4 \\cdot 1 \\cdot 1 = -4",
                        values("Δ", "-4")),
                Step.of("quadratic.noRealRoots", "\\Delta < 0 \\Rightarrow x \\in \\varnothing")), solution.steps());
        assertEquals(EquationSolution.none(), solution.result());
    }

    @Test
    void aNegativeLeadingCoefficientStillListsTheSmallerRootFirst() {
        final List<Step> steps = steps(polynomial(-1, 0, 4), polynomial(0)).steps();
        assertEquals(Step.of("quadratic.discriminant",
                "\\Delta = b^{2} - 4ac = 0^{2} - 4 \\cdot \\left(-1\\right) \\cdot 4 = 16", values("Δ", "16")), steps.get(1));
        assertEquals(Step.of("quadratic.formula", "x = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{0 \\pm \\sqrt{16}}{-2}"),
                steps.get(2));
        assertEquals(Step.of("quadratic.simplifyRoot", "\\sqrt{16} = 4"), steps.get(3));
        assertEquals(Step.of("quadratic.roots", "x = -2 \\text{ or } x = 2", values("x₁", "-2", "x₂", "2")), steps.get(4));
    }

    @Test
    void withoutASquaredTermTheStepsAreLinear() {
        final Solution<EquationSolution> solution = steps(polynomial(1, 1), polynomial(3));
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "x - 2 = 0"),
                Step.of("linear.addConstant", "x = 2", Map.of("c", "2"))), solution.steps());
        assertEquals(EquationSolution.ofRoots(Map.of(2.0, 1)), solution.result());
    }

    @Test
    void theSquaredTermsCancel() {
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "2x = 0"),
                Step.of("linear.divide", "x = 0", Map.of("a", "2"))),
                steps(polynomial(1, 2, 0), polynomial(1, 0, 0)).steps());
    }

    @Test
    void theVariableIsWrittenAsLatex() {
        final List<Step> steps = steps(polynomial("t1", 1, 0, -9), polynomial("t1", 0)).steps();
        assertEquals("t_{1}^{2} - 9 = 0", steps.get(0).latex());
        assertEquals("t_{1} = -3 \\text{ or } t_{1} = 3", steps.get(4).latex());
    }

    @Test
    void theResultMatchesSolve() {
        for (final double[] coefficients : List.of(new double[]{1, -5, 6}, new double[]{4, 4, 1},
                new double[]{3, 1, 7}, new double[]{0, 2, 1})) {
            final QuadraticEquation equation = new QuadraticEquation(polynomial(coefficients), polynomial(0));
            assertEquals(equation.solve(), equation.solveWithSteps().result());
        }
    }

    @Test
    void theRootsStepListsTheRootsInTheAnswersOrder() {
        // (x - r)(x - s) = x^2 - (r + s)x + rs for 10,000 pairs of distinct whole-number roots,
        // with both signs of leading coefficient
        for (int r = -50; r < 50; r++) {
            for (int k = 1; k <= 100; k++) {
                final int s = r + k;
                final double sign = (r + k) % 2 == 0 ? 1 : -1;
                final Solution<EquationSolution> solution = steps(
                        polynomial(sign, -sign * (r + s), sign * r * s), polynomial(0));
                final List<Double> answer = List.copyOf(solution.result().roots().keySet());
                final Step roots = solution.steps().get(solution.steps().size() - 1);
                assertEquals("quadratic.roots", roots.rule());
                assertEquals(Latex.number(answer.get(0)), roots.values().get("x₁"));
                assertEquals(Latex.number(answer.get(1)), roots.values().get("x₂"));
            }
        }
    }
}
