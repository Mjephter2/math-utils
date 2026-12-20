package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LinearEquation#solveWithSteps()}.
 */
class LinearEquationStepsTests {

    /** Polynomial in the variable from coefficients listed from the highest power down to the constant. */
    static PolynomialFunction polynomial(final String variable, final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], variable, degree - i));
        }
        return new PolynomialFunction(terms, "p", variable);
    }

    static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        return polynomial("x", coefficientsHighToLow);
    }

    private static Solution<EquationSolution> steps(final PolynomialFunction left, final PolynomialFunction right) {
        return new LinearEquation(left, right).solveWithSteps();
    }

    @Test
    void termsOnBothSides() {
        final Solution<EquationSolution> solution = steps(polynomial(3, 1), polynomial(1, 5));
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "2x - 4 = 0"),
                Step.of("linear.addConstant", "2x = 4", Map.of("c", "4")),
                Step.of("linear.divide", "x = 2", Map.of("a", "2"))), solution.steps());
        assertEquals(EquationSolution.ofRoots(Map.of(2.0, 1)), solution.result());
    }

    @Test
    void aRightSideOfZeroNeedsNoMove() {
        assertEquals(List.of(Step.of("linear.moveConstant", "x = -4", Map.of("c", "4"))),
                steps(polynomial(1, 4), polynomial(0)).steps());
    }

    @Test
    void noConstantNeedsOnlyTheDivision() {
        assertEquals(List.of(Step.of("linear.divide", "x = 0", Map.of("a", "2"))),
                steps(polynomial(2, 0), polynomial(0)).steps());
    }

    @Test
    void anEquationAlreadySolvedHasOneStep() {
        final Solution<EquationSolution> solution = steps(polynomial(1, 0), polynomial(0));
        assertEquals(List.of(Step.of("equation.solved", "x = 0")), solution.steps());
        assertEquals(EquationSolution.ofRoots(Map.of(0.0, 1)), solution.result());
    }

    @Test
    void movingTheTermsCanSolveIt() {
        assertEquals(List.of(Step.of("equation.moveTermsLeft", "x = 0")),
                steps(polynomial(1, 3), polynomial(3)).steps());
    }

    @Test
    void aCoefficientOfMinusOneIsStillDividedBy() {
        assertEquals(List.of(
                Step.of("linear.moveConstant", "-x = -2", Map.of("c", "2")),
                Step.of("linear.divide", "x = 2", Map.of("a", "-1"))), steps(polynomial(-1, 2), polynomial(0)).steps());
    }

    @Test
    void aRootThatIsNotWholeIsAFraction() {
        assertEquals(List.of(
                Step.of("linear.moveConstant", "4x = -1", Map.of("c", "1")),
                Step.of("linear.divide", "x = -\\frac{1}{4}", Map.of("a", "4"))), steps(polynomial(4, 1), polynomial(0)).steps());
    }

    @Test
    void noVariableAndNoSolution() {
        final Solution<EquationSolution> solution = steps(polynomial(5), polynomial(0));
        assertEquals(List.of(
                Step.of("linear.noVariable", "5 = 0"),
                Step.of("equation.neverTrue", "x \\in \\varnothing")), solution.steps());
        assertEquals(EquationSolution.none(), solution.result());
    }

    @Test
    void theVariableCancelsAndNothingSolvesIt() {
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "1 = 0"),
                Step.of("equation.neverTrue", "x \\in \\varnothing")), steps(polynomial(1, 1), polynomial(1, 0)).steps());
    }

    @Test
    void bothSidesEqualAndEveryNumberSolvesIt() {
        final Solution<EquationSolution> solution = steps(polynomial(1, 1), polynomial(1, 1));
        assertEquals(List.of(
                Step.of("equation.moveTermsLeft", "0 = 0"),
                Step.of("equation.alwaysTrue", "x \\in \\mathbb{R}")), solution.steps());
        assertEquals(new LinearEquation(polynomial(1, 1), polynomial(1, 1)).solve(), solution.result());
    }

    @Test
    void zeroEqualsZeroWithoutAMove() {
        assertEquals(List.of(
                Step.of("linear.noVariable", "0 = 0"),
                Step.of("equation.alwaysTrue", "x \\in \\mathbb{R}")), steps(polynomial(0), polynomial(0)).steps());
    }

    @Test
    void theVariableIsWrittenAsLatex() {
        assertEquals(List.of(
                Step.of("linear.addConstant", "3\\theta = 6", Map.of("c", "6")),
                Step.of("linear.divide", "\\theta = 2", Map.of("a", "3"))),
                steps(polynomial("theta", 3, -6), polynomial("theta", 0)).steps());
    }

    @Test
    void theResultMatchesSolve() {
        final LinearEquation equation = new LinearEquation(polynomial(7, -3), polynomial(2, 9));
        assertEquals(equation.solve(), equation.solveWithSteps().result());
    }
}
