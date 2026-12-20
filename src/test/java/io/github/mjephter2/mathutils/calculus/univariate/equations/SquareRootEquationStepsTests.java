package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import io.github.mjephter2.mathutils.steps.Explanations;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link SquareRootEquation#solveWithSteps()}.
 */
class SquareRootEquationStepsTests {

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static SquareRootFunction sqrt(final UnivariateFunction body) {
        return new SquareRootFunction("r", "x", body);
    }

    private static SquareRootEquation equation(final SquareRootFunction left, final UnivariateFunction right) {
        return SquareRootEquation.builder().leftSide(left).rightSide(right).build();
    }

    private static List<Step> steps(final SquareRootFunction left, final UnivariateFunction right) {
        return equation(left, right).solveWithSteps().steps();
    }

    /** Values in the order given: name, value, name, value, ... */
    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    @Test
    void aFalseSolutionAddedBySquaringIsRejected() {
        // √(x + 2) = x
        final List<Step> steps = steps(sqrt(polynomial(1, 2)), polynomial(1, 0));
        assertEquals(List.of(
                Step.of("sqrtEquation.square", "x + 2 = x^{2}"),
                new Step("sqrtEquation.solveSquared", "x \\in \\{-1, 2\\}", Map.of(),
                        new QuadraticEquation(polynomial(1, 2), polynomial(1, 0, 0)).solveWithSteps().steps()),
                Step.of("sqrtEquation.checkRejected", "x = -1: \\quad \\sqrt{1} = 1 \\ne -1",
                        values("variable", "x", "candidate", "-1", "left", "1", "right", "-1")),
                Step.of("sqrtEquation.checkKept", "x = 2: \\quad \\sqrt{4} = 2 = 2",
                        values("variable", "x", "candidate", "2", "left", "2", "right", "2")),
                Step.of("sqrtEquation.solutions", "x \\in \\{2\\}")), steps);
    }

    @Test
    void twoSquareRootsAreComparedUnderTheRoots() {
        // √(x + 3) = √(2x - 1)
        final List<Step> steps = steps(sqrt(polynomial(1, 3)), sqrt(polynomial(2, -1)));
        assertEquals(Step.of("sqrtEquation.squareBothRoots", "x + 3 = 2x - 1"), steps.get(0));
        assertEquals("x \\in \\{4\\}", steps.get(1).latex());
        assertEquals(Step.of("sqrtEquation.checkKept", "x = 4: \\quad \\sqrt{7} = \\sqrt{7}",
                values("variable", "x", "candidate", "4", "left", "\u221A7", "right", "\u221A7")), steps.get(2));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\{4\\}"), steps.get(3));
    }

    @Test
    void aCandidateUnderANegativeRootIsRejected() {
        // √(x - 5) = √(-x + 1): x = 3 makes both bodies -2
        final List<Step> steps = steps(sqrt(polynomial(1, -5)), sqrt(polynomial(-1, 1)));
        assertEquals(Step.of("sqrtEquation.checkUndefined", "x = 3: \\quad -2 < 0",
                values("variable", "x", "candidate", "3", "body", "-2")), steps.get(2));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\varnothing"), steps.get(3));
    }

    @Test
    void aSquaredEquationWithoutSolutionsLeavesNothingToCheck() {
        // √(x² + 1) = 0 squares to x² + 1 = 0
        final List<Step> steps = steps(sqrt(polynomial(1, 0, 1)), polynomial(0));
        assertEquals(List.of("sqrtEquation.square", "sqrtEquation.solveSquared", "sqrtEquation.solutions"),
                steps.stream().map(Step::rule).toList());
        assertEquals("x \\in \\varnothing", steps.get(1).latex());
        assertEquals("x \\in \\varnothing", steps.get(2).latex());
    }

    @Test
    void anIdentityAfterSquaringHoldsWhereTheRightSideIsNotNegative() {
        // √(x²) = x
        assertEquals(List.of(
                Step.of("sqrtEquation.square", "x^{2} = x^{2}"),
                Step.of("sqrtEquation.identity", "x \\ge 0"),
                Step.of("sqrtEquation.solutions", "x \\in [0, \\infty)")),
                steps(sqrt(polynomial(1, 0, 0)), polynomial(1, 0)));
    }

    @Test
    void anIdentityOfTwoRootsHoldsWhereTheBodyIsNotNegative() {
        // √(x - 1) = √(x - 1)
        assertEquals(List.of(
                Step.of("sqrtEquation.squareBothRoots", "x - 1 = x - 1"),
                Step.of("sqrtEquation.identity", "x - 1 \\ge 0"),
                Step.of("sqrtEquation.solutions", "x \\in [1, \\infty)")),
                steps(sqrt(polynomial(1, -1)), sqrt(polynomial(1, -1))));
    }

    @Test
    void aConstantRightSideIsSquared() {
        // √(x) = 3, with the right side a ConstantFunction
        final ConstantFunction three = ConstantFunction.builder().funcName("c").value(3).build();
        final List<Step> steps = steps(sqrt(polynomial(1, 0)), three);
        assertEquals(Step.of("sqrtEquation.square", "x = 9"), steps.get(0));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\{9\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void aSquaredEquationAboveDegreeTwoHasNoSubsteps() {
        // √(x³) = x squares to x³ = x², with candidates 0 and 1
        final List<Step> steps = steps(sqrt(polynomial(1, 0, 0, 0)), polynomial(1, 0));
        assertEquals(Step.of("sqrtEquation.solveSquared", "x \\in \\{0, 1\\}"), steps.get(1));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\{0, 1\\}"), steps.get(4));
    }

    @Test
    void theResultIsTheSolutionSolveGives() {
        final SquareRootEquation equation = equation(sqrt(polynomial(1, 2)), polynomial(1, 0));
        assertEquals(equation.solve(), equation.solveWithSteps().result());
    }

    @Test
    void manyEquationsGiveTheSameSolutionAsSolve() {
        for (int c = -2_000; c <= 2_000; c++) {
            final SquareRootEquation equation = equation(sqrt(polynomial(1, c)), polynomial(1, -1));
            final Solution<EquationSolution> solution = equation.solveWithSteps();
            assertEquals(equation.solve(), solution.result());
            assertEquals("sqrtEquation.solutions", solution.steps().get(solution.steps().size() - 1).rule());
        }
    }

    @Test
    void aHighDegreeBodyIsSolved() {
        final double[] coefficients = new double[301];
        coefficients[0] = 1;
        coefficients[300] = 3;
        // √(x^300 + 3) = 2 squares to x^300 + 3 = 4, with candidates -1 and 1
        final List<Step> steps = steps(sqrt(polynomial(coefficients)), polynomial(2));
        assertEquals(Step.of("sqrtEquation.checkKept", "x = -1: \\quad \\sqrt{4} = 2 = 2",
                values("variable", "x", "candidate", "-1", "left", "2", "right", "2")), steps.get(2));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\{-1, 1\\}"), steps.get(steps.size() - 1));
    }

    @Test
    void theChecksNameTheEquationsOwnVariable() {
        // √(t + 2) = t: t = -1 is rejected and t = 2 is kept
        final PolynomialFunction body = new PolynomialFunction(
                List.of(new PolynomialTerm(1, "t", 1), new PolynomialTerm(2, "t", 0)), "p", "t");
        final PolynomialFunction right = new PolynomialFunction(
                List.of(new PolynomialTerm(1, "t", 1)), "q", "t");
        final List<Step> steps = equation(new SquareRootFunction("r", "t", body), right).solveWithSteps().steps();
        assertEquals("Check t = -1 in the original equation: the left side is 1 but the right side is -1, "
                + "so it is not a solution.", Explanations.of(steps.get(2)));
        assertEquals("Check t = 2 in the original equation: the left side is 2 and the right side is 2, "
                + "so it is a solution.", Explanations.of(steps.get(3)));
    }

}
