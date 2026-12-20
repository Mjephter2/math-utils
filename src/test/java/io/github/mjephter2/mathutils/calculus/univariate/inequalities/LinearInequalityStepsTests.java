package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link LinearInequality#solveWithSteps()}.
 */
class LinearInequalityStepsTests {

    /** Polynomial in the variable from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final String variable, final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], variable, degree - i));
        }
        return new PolynomialFunction(terms, "p", variable);
    }

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        return polynomial("x", coefficientsHighToLow);
    }

    private static Solution<RealSet> steps(final InequalityType type, final PolynomialFunction left,
                                          final PolynomialFunction right) {
        return new LinearInequality(type, left, right).solveWithSteps();
    }

    @Test
    void dividingByAPositiveCoefficient() {
        final Solution<RealSet> solution = steps(InequalityType.LESS_THAN, polynomial(3, 1), polynomial(1, 4));
        assertEquals(List.of(
                Step.of("inequality.collect", "2x < 3"),
                Step.of("inequality.divide", "x < \\frac{3}{2}", Map.of("a", "2")),
                Step.of("inequality.interval", "x \\in (-\\infty, \\frac{3}{2})")), solution.steps());
        assertEquals(new LinearInequality(InequalityType.LESS_THAN, polynomial(3, 1), polynomial(1, 4)).solve(),
                solution.result());
    }

    @Test
    void dividingByANegativeCoefficientFlipsTheSign() {
        assertEquals(List.of(
                Step.of("inequality.collect", "-2x \\le 6"),
                Step.of("inequality.divideAndFlip", "x \\ge -3", Map.of("a", "-2")),
                Step.of("inequality.interval", "x \\in [-3, \\infty)")),
                steps(InequalityType.LESS_THAN_OR_EQUAL_TO, polynomial(-2, 1), polynomial(7)).steps());
    }

    @Test
    void aCoefficientOfMinusOneFlipsTheSign() {
        assertEquals(List.of(
                Step.of("inequality.collect", "-x > 2"),
                Step.of("inequality.divideAndFlip", "x < -2", Map.of("a", "-1")),
                Step.of("inequality.interval", "x \\in (-\\infty, -2)")),
                steps(InequalityType.GREATER_THAN, polynomial(-1, 0), polynomial(2)).steps());
    }

    @Test
    void aCoefficientOfOneNeedsNoDivision() {
        assertEquals(List.of(
                Step.of("inequality.collect", "x \\ge 0"),
                Step.of("inequality.interval", "x \\in [0, \\infty)")),
                steps(InequalityType.GREATER_THAN_OR_EQUAL_TO, polynomial(1, 0), polynomial(0)).steps());
    }

    @Test
    void notEqualToHasNoDirectionToFlip() {
        assertEquals(List.of(
                Step.of("inequality.collect", "-4x \\ne 8"),
                Step.of("inequality.divide", "x \\ne -2", Map.of("a", "-4")),
                Step.of("inequality.interval", "x \\in (-\\infty, -2) \\cup (-2, \\infty)")),
                steps(InequalityType.NOT_EQUAL_TO, polynomial(-4, 0), polynomial(8)).steps());
    }

    @Test
    void equalToIsSolvedAsAnEquation() {
        assertEquals(List.of(
                Step.of("inequality.collect", "-2x = 4"),
                Step.of("inequality.divide", "x = -2", Map.of("a", "-2")),
                Step.of("inequality.interval", "x \\in \\{-2\\}")),
                steps(InequalityType.EQUAL_TO, polynomial(-2, 0), polynomial(4)).steps());
    }

    @Test
    void theVariableCancelsAndItAlwaysHolds() {
        final Solution<RealSet> solution = steps(InequalityType.LESS_THAN, polynomial(1, 1), polynomial(1, 2));
        assertEquals(List.of(
                Step.of("inequality.noVariable", "0 < 1"),
                Step.of("inequality.alwaysTrue", "x \\in \\mathbb{R}")), solution.steps());
        assertEquals(RealSet.all(), solution.result());
    }

    @Test
    void theVariableCancelsAndItNeverHolds() {
        final Solution<RealSet> solution = steps(InequalityType.GREATER_THAN, polynomial(1, 1), polynomial(1, 2));
        assertEquals(List.of(
                Step.of("inequality.noVariable", "0 > 1"),
                Step.of("inequality.neverTrue", "x \\in \\varnothing")), solution.steps());
        assertEquals(RealSet.empty(), solution.result());
    }

    @Test
    void theVariableIsWrittenAsLatex() {
        assertEquals(Step.of("inequality.interval", "\\theta \\in (2, \\infty)"),
                steps(InequalityType.GREATER_THAN, polynomial("theta", 1, -2), polynomial("theta", 0)).steps().get(1));
    }

    @ParameterizedTest
    @EnumSource(InequalityType.class)
    void theResultMatchesSolveForEveryType(final InequalityType type) {
        for (final double[] left : List.of(new double[]{3, 1}, new double[]{-3, 1}, new double[]{0, 5})) {
            final LinearInequality inequality = new LinearInequality(type, polynomial(left), polynomial(2));
            assertEquals(inequality.solve(), inequality.solveWithSteps().result());
        }
    }
    @Test
    void veryLargeCoefficientsAreWrittenInFull() {
        assertEquals(List.of(
                Step.of("inequality.collect", "2000000000000x < 6000000000000"),
                Step.of("inequality.divide", "x < 3", Map.of("a", "2000000000000")),
                Step.of("inequality.interval", "x \\in (-\\infty, 3)")),
                steps(InequalityType.LESS_THAN, polynomial(2e12, 0), polynomial(6e12)).steps());
    }

    @Test
    void manyInequalitiesGiveTheSameSetAsSolve() {
        for (int a = -50_000; a <= 50_000; a++) {
            if (a == 0) {
                continue;
            }
            final LinearInequality inequality =
                    new LinearInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO, polynomial(a, a % 7), polynomial(3));
            final Solution<RealSet> solution = inequality.solveWithSteps();
            assertEquals(inequality.solve(), solution.result());
            assertEquals("inequality.interval", solution.steps().get(solution.steps().size() - 1).rule());
        }
    }
}
