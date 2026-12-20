package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static io.github.mjephter2.mathutils.calculus.univariate.equations.LinearEquationStepsTests.polynomial;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that linear and quadratic equations give their roots exactly, as fractions and square roots.
 */
class ExactRootsTests {

    private static ExactNumber sqrt(final long value) {
        return ExactNumber.of(value).sqrt().orElseThrow();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x/3 = 1/9; {1/3}",
            "3x = 1; {1/3}",
            "3x + 1 = 0; {-1/3}",
            "4x = 2; {1/2}",
            "2x = 4; {2}",
            "0.1x + 0.2 = 0.3; {1}",
            "0.3x = 0.1; {1/3}",
            "7x = 22; {22/7}",
            "x^2 = 2; {-√2, √2}",
            "x^2 = 4; {-2, 2}",
            "x^2 - 2x - 1 = 0; {1 - √2, 1 + √2}",
            "x^2 - x - 1 = 0; {(1 - √5)/2, (1 + √5)/2}",
            "3x^2 = x; {0, 1/3}",
            "x^2 = 0.5; {-√2/2, √2/2}",
            "2x^2 + 3x - 2 = 0; {-2, 1/2}",
            "4x^2 + 4x + 1 = 0; {-1/2 (×2)}",
            "9x^2 = 4; {-2/3, 2/3}",
            "x^2 = 12; {-2√3, 2√3}",
            "x^2/3 = 1; {-√3, √3}",
            "x^2 + x + 1 = 0; ∅"})
    void answersAreExact(final String equation, final String expected) {
        assertEquals(expected, Functions.parseEquation(equation).solve().toString());
    }

    @Test
    void theDoublesAreTheNearestOnesToTheExactRoots() {
        final EquationSolution solution = new QuadraticEquation(polynomial(1, 0, -2), polynomial(0)).solve();
        assertEquals(Map.of(-Math.sqrt(2), 1, Math.sqrt(2), 1), solution.roots());
        assertEquals(Map.of(-Math.sqrt(2), sqrt(2).negate(), Math.sqrt(2), sqrt(2)), solution.exactRoots());
        assertEquals(Map.of(1.0 / 3, 1), new LinearEquation(polynomial(3, -1), polynomial(0)).solve().roots());
    }

    @Test
    void aDoubleRootKeepsItsMultiplicity() {
        final EquationSolution solution = new QuadraticEquation(polynomial(9, -6, 1), polynomial(0)).solve();
        assertEquals(Map.of(1.0 / 3, 2), solution.roots());
        assertEquals(Map.of(1.0 / 3, ExactNumber.fraction(1, 3)), solution.exactRoots());
    }

    @Test
    void polynomialEquationsOfDegreeTwoOrLessAreExact() {
        assertEquals("{-√2, √2}", new PolynomialEquation(polynomial(1, 0, -2), polynomial(0)).solve().toString());
        assertEquals("{1/3}", new PolynomialEquation(polynomial(3, -1), polynomial(0)).solve().toString());
    }

    @Test
    void anEquationWithoutTheVariableHasNoExactRoots() {
        assertTrue(new LinearEquation(polynomial(0, 1), polynomial(0)).solve().exactRoots().isEmpty());
        assertTrue(new QuadraticEquation(polynomial(0, 0, 0), polynomial(0)).solve().exactRoots().isEmpty());
    }

    @Test
    void aCoefficientThatIsNotFiniteIsSolvedWithDoubles() {
        final EquationSolution linear = new LinearEquation(polynomial(Double.POSITIVE_INFINITY, 1), polynomial(0)).solve();
        assertEquals(Map.of(0.0, 1), linear.roots());
        assertTrue(linear.exactRoots().isEmpty());
        final LinearEquation infiniteConstant = new LinearEquation(polynomial(1, Double.NEGATIVE_INFINITY),
                polynomial(0));
        assertThrows(IllegalArgumentException.class, infiniteConstant::solve);
        assertEquals(EquationSolution.none(),
                new QuadraticEquation(polynomial(1, Double.NaN, 1), polynomial(0)).solve());
        assertEquals(EquationSolution.none(),
                new QuadraticEquation(polynomial(Double.NaN, 0, 1), polynomial(0)).solve());
        assertEquals(EquationSolution.none(),
                new QuadraticEquation(polynomial(1, 0, Double.NaN), polynomial(0)).solve());
        assertEquals(EquationSolution.none(),
                new QuadraticEquation(polynomial(1, 0, Double.POSITIVE_INFINITY), polynomial(0)).solve());
        // An infinite b makes Δ infinite and the roots not numbers.
        final QuadraticEquation infiniteB = new QuadraticEquation(polynomial(1, Double.POSITIVE_INFINITY, 0), polynomial(0));
        assertThrows(IllegalArgumentException.class, infiniteB::solve);
    }

    @Test
    void rootsTooLargeForADoubleThrow() {
        // 1e-300 x² + 1e300 x = 0 has the roots 0 and -1e600.
        assertThrows(IllegalArgumentException.class,
                () -> new QuadraticEquation(polynomial(1e-300, 1e300, 0), polynomial(0)).solve());
    }

    @Test
    void largeCoefficientsStayExactAndQuick() {
        // (x - 12345)(x - 67891) = x² - 80236x + 838114395
        assertEquals("{12345, 67891}",
                new QuadraticEquation(polynomial(1, -80_236, 838_114_395), polynomial(0)).solve().toString());
        // (3x - 1)(7x + 2) · 10^12
        assertEquals("{-2/7, 1/3}",
                new QuadraticEquation(polynomial(21e12, -1e12, -2e12), polynomial(0)).solve().toString());
        for (int k = 1; k <= 2_000; k++) {
            final EquationSolution roots = new QuadraticEquation(polynomial(k, 0, -2L * k * k), polynomial(0)).solve();
            assertEquals(sqrt(2L * k), roots.exactRoots().get(Math.sqrt(2.0 * k)));
        }
    }

    @Test
    void theStepsShowTheExactRoots() {
        final List<Step> steps = new QuadraticEquation(polynomial(1, -2, -1), polynomial(0)).solveWithSteps().steps();
        assertEquals(List.of(
                Step.of("quadratic.formula", "x = \\frac{-b \\pm \\sqrt{\\Delta}}{2a} = \\frac{2 \\pm \\sqrt{8}}{2}"),
                Step.of("quadratic.simplifyRoot", "\\sqrt{8} = 2\\sqrt{2}"),
                Step.of("quadratic.roots", "x = 1 - \\sqrt{2} \\text{ or } x = 1 + \\sqrt{2}",
                        Map.of("x₁", "1 - √2", "x₂", "1 + √2"))), steps.subList(2, 5));
    }

    @Test
    void aSquareRootAlreadyAsSimpleAsItGetsIsNotSimplified() {
        final List<Step> steps = new QuadraticEquation(polynomial(1, 1, -1), polynomial(0)).solveWithSteps().steps();
        assertEquals(List.of("quadratic.coefficients", "quadratic.discriminant", "quadratic.formula", "quadratic.roots"),
                steps.stream().map(Step::rule).toList());
        assertEquals("x = \\frac{-1 - \\sqrt{5}}{2} \\text{ or } x = \\frac{-1 + \\sqrt{5}}{2}", steps.get(3).latex());
    }

    @Test
    void aFractionDiscriminantIsExact() {
        // x² + x/3 - 1/6: Δ = 1/9 + 2/3 = 7/9, √(7/9) = √7/3
        final List<Step> steps = new QuadraticEquation(polynomial(1, 1.0 / 3, -1.0 / 6), polynomial(0))
                .solveWithSteps().steps();
        assertEquals(Step.of("quadratic.coefficients", steps.get(0).latex(), Map.of("a", "1", "b", "1/3", "c", "-1/6")),
                steps.get(0));
        assertEquals("\\Delta = b^{2} - 4ac = \\left(\\frac{1}{3}\\right)^{2} - 4 \\cdot 1 \\cdot \\left(-\\frac{1}{6}\\right) = \\frac{7}{9}",
                steps.get(1).latex());
        assertEquals(Map.of("Δ", "7/9"), steps.get(1).values());
        assertEquals("\\sqrt{\\frac{7}{9}} = \\frac{\\sqrt{7}}{3}", steps.get(3).latex());
        assertEquals("x = \\frac{-1 - \\sqrt{7}}{6} \\text{ or } x = \\frac{-1 + \\sqrt{7}}{6}", steps.get(4).latex());
    }

    @Test
    void aDoubleRootIsAFraction() {
        final List<Step> steps = new QuadraticEquation(polynomial(9, -6, 1), polynomial(0)).solveWithSteps().steps();
        assertEquals(Step.of("quadratic.doubleRoot", "x = \\frac{-b}{2a} = \\frac{6}{18} = \\frac{1}{3}"), steps.get(2));
    }

    @Test
    void aLinearRootIsAFractionInTheSteps() {
        assertEquals(List.of(
                Step.of("linear.addConstant", "3x = 1", Map.of("c", "1")),
                Step.of("linear.divide", "x = \\frac{1}{3}", Map.of("a", "3"))),
                new LinearEquation(polynomial(3, -1), polynomial(0)).solveWithSteps().steps());
        assertEquals(List.of(
                Step.of("linear.addConstant", "\\frac{1}{3}x = \\frac{1}{9}", Map.of("c", "1/9")),
                Step.of("linear.divide", "x = \\frac{1}{3}", Map.of("a", "1/3"))),
                new LinearEquation(polynomial(1.0 / 3, -1.0 / 9), polynomial(0)).solveWithSteps().steps());
    }
}
