package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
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
 * Tests for sin, cos or tan of a linear angle equal to a number, whose roots come in families
 * such as π/6 + 2kπ.
 */
class TrigonometricEquationTests {

    private static EquationSolution solve(final String text) {
        return Functions.parseEquation(text).solve();
    }

    private static List<String> rules(final List<Step> steps) {
        return steps.stream().map(Step::rule).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sin(x) = 1/2; {π/6 + 2kπ, 5π/6 + 2kπ : k ∈ ℤ}",
            "sin(x) = -1/2; {7π/6 + 2kπ, 11π/6 + 2kπ : k ∈ ℤ}",
            "sin(x) = sqrt(2)/2; {π/4 + 2kπ, 3π/4 + 2kπ : k ∈ ℤ}",
            "sin(x) = -sqrt(3)/2; {4π/3 + 2kπ, 5π/3 + 2kπ : k ∈ ℤ}",
            "sin(x) = 1; {π/2 + 2kπ : k ∈ ℤ}",
            "sin(x) = -1; {3π/2 + 2kπ : k ∈ ℤ}",
            "sin(x) = 0; {kπ : k ∈ ℤ}",
            "cos(x) = 1; {2kπ : k ∈ ℤ}",
            "cos(x) = -1; {π + 2kπ : k ∈ ℤ}",
            "cos(x) = 0; {π/2 + kπ : k ∈ ℤ}",
            "cos(x) = 1/2; {π/3 + 2kπ, 5π/3 + 2kπ : k ∈ ℤ}",
            "cos(x) = -1/2; {2π/3 + 2kπ, 4π/3 + 2kπ : k ∈ ℤ}",
            "cos(x) = sqrt(3)/2; {π/6 + 2kπ, 11π/6 + 2kπ : k ∈ ℤ}",
            "cos(x) = -sqrt(3)/2; {5π/6 + 2kπ, 7π/6 + 2kπ : k ∈ ℤ}",
            "cos(x) = -sqrt(2)/2; {3π/4 + 2kπ, 5π/4 + 2kπ : k ∈ ℤ}",
            "tan(x) = 0; {kπ : k ∈ ℤ}",
            "tan(x) = 1; {π/4 + kπ : k ∈ ℤ}",
            "tan(x) = -1; {3π/4 + kπ : k ∈ ℤ}",
            "tan(x) = sqrt(3); {π/3 + kπ : k ∈ ℤ}",
            "tan(x) = -sqrt(3)/3; {5π/6 + kπ : k ∈ ℤ}",
            "1/2 = sin(x); {π/6 + 2kπ, 5π/6 + 2kπ : k ∈ ℤ}",
            "sin(x) - 1/2 = 0; {π/6 + 2kπ, 5π/6 + 2kπ : k ∈ ℤ}",
            "2cos(x) + 1 = 0; {2π/3 + 2kπ, 4π/3 + 2kπ : k ∈ ℤ}",
            "cos(2x) = -1/2; {π/3 + kπ, 2π/3 + kπ : k ∈ ℤ}",
            "sin(x/2) = 1; {π + 4kπ : k ∈ ℤ}",
            "sin(-x) = 1; {3π/2 + 2kπ : k ∈ ℤ}",
            "sin(x + pi/4) = 0; {3π/4 + kπ : k ∈ ℤ}",
            "sin(3x + 1) = sqrt(3)/2; {(π - 3)/9 + 2kπ/3, (2π - 3)/9 + 2kπ/3 : k ∈ ℤ}",
            "cos(pi x) = 1/2; {1/3 + 2k, 5/3 + 2k : k ∈ ℤ}",
            "sin(2 pi x) = 0; {k/2 : k ∈ ℤ}",
            "sin(x) = 1/3; {0.3398… + 2kπ, 2.8018… + 2kπ : k ∈ ℤ}",
            "tan(x) = 2; {1.1071… + kπ : k ∈ ℤ}",
            "sin(x + sqrt(5)) = 1/2; {0.3819… + 2kπ, 4.5707… + 2kπ : k ∈ ℤ}",
            "sin(x + 1/8) = 1/2; {(4π - 3)/24 + 2kπ, (20π - 3)/24 + 2kπ : k ∈ ℤ}",
            "sin(sqrt(2) x) = 1/2; {0.3702… + k·4.4429…, 1.8512… + k·4.4429… : k ∈ ℤ}",
            "cos(x) = 1/3; {1.231… + 2kπ, 5.0522… + 2kπ : k ∈ ℤ}",
            "sin(e x) = 1/2; {0.1926… + k·2.3115…, 0.9631… + k·2.3115… : k ∈ ℤ}",
            "sin(x + e) = 1/2; {4.0885… + 2kπ, 6.1829… + 2kπ : k ∈ ℤ}",
            "cos(x) = 2; ∅",
            "sin(x) = -1.5; ∅",
            "abs(sin(x)) = 1/2; {π/6 + 2kπ, 5π/6 + 2kπ, 7π/6 + 2kπ, 11π/6 + 2kπ : k ∈ ℤ}",
            "abs(cos(x)) = 1; {2kπ, π + 2kπ : k ∈ ℤ}",
    })
    void solvesWithFamiliesOfRoots(final String equation, final String expected) {
        assertEquals(expected, solve(equation).toString());
        assertEquals(expected, Functions.solveEquationWithSteps(equation).result().toString());
    }

    @Test
    void everyListedRootSolvesTheEquation() {
        for (final String text : List.of("sin(3x + 1) = sqrt(3)/2", "cos(2x) = -1/2", "tan(x) = 2", "sin(x) = 1/3",
                "sin(sqrt(2) x) = 1/2", "cos(pi x) = 1/2",
                "cos(x) = 1/3", "sin(e x) = 1/2", "sin(x + e) = 1/2")) {
            final Equation equation = Functions.parseEquation(text);
            final RealSet roots = equation.solve().rootsIn(Range.closed(-20, 20));
            assertTrue(roots.getIntervals().size() >= 6, text);
            for (final Range root : roots.getIntervals()) {
                final double x = root.getLowerBound();
                assertEquals(0, equation.getLeftSide().evaluate(x) - equation.getRightSide().evaluate(x), 1e-9, text + " at " + x);
            }
        }
    }

    @Test
    void anglesThenSolutionsWithSteps() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("sin(x) = 1/2");
        assertEquals(List.of("trigonometricEquation.angles", "trigonometricEquation.solutions"), rules(solution.steps()));
        assertEquals("\\sin\\left(x\\right) = \\frac{1}{2} \\iff x = \\frac{\\pi}{6} + 2k\\pi \\text{ or } x = \\frac{5\\pi}{6} + 2k\\pi",
                solution.steps().get(0).latex());
        assertEquals("sin", solution.steps().get(0).values().get("function"));
        assertEquals("1/2", solution.steps().get(0).values().get("number"));
        assertEquals("x \\in \\{\\frac{\\pi}{6} + 2k\\pi, \\frac{5\\pi}{6} + 2k\\pi\\}, \\quad k \\in \\mathbb{Z}",
                solution.steps().get(1).latex());
    }

    @Test
    void solvesALinearAngleForTheVariableInItsOwnStep() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("cos(2x) = -1/2");
        assertEquals(List.of("trigonometricEquation.angles", "trigonometricEquation.solveForX",
                "trigonometricEquation.solutions"), rules(solution.steps()));
        assertEquals("x = \\frac{\\pi}{3} + k\\pi \\text{ or } x = \\frac{2\\pi}{3} + k\\pi", solution.steps().get(1).latex());
        assertEquals("√3/2", Functions.solveEquationWithSteps("sin(x) = sqrt(3)/2").steps().get(0).values().get("number"));
        assertEquals("2", Functions.solveEquationWithSteps("tan(x) = 2").steps().get(0).values().get("number"));
    }

    @Test
    void findsNoSolutionBeyondPlusOrMinusOne() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("cos(x) = 2");
        assertEquals(List.of("trigonometricEquation.outOfRange"), rules(solution.steps()));
        assertEquals("\\cos\\left(x\\right) = 2", solution.steps().get(0).latex());
        assertEquals("cos", solution.steps().get(0).values().get("function"));
        assertTrue(solution.result().isEmpty());
    }

    @Test
    void isolatesTheFunctionFirst() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("sin(x) - 1/2 = 0");
        assertEquals(List.of("equation.isolate", "trigonometricEquation.angles", "trigonometricEquation.solutions"),
                rules(solution.steps()));
        assertEquals("\\sin\\left(x\\right) = 0.5", solution.steps().get(0).latex());
    }

    @Test
    void splitsAnAbsoluteValueOfSinIntoTwoFamiliesEach() {
        final Solution<EquationSolution> solution = Functions.solveEquationWithSteps("abs(sin(x)) = 1/2");
        assertEquals("\\sin\\left(x\\right) = 0.5: \\quad x \\in \\{\\frac{\\pi}{6} + 2k\\pi, \\frac{5\\pi}{6} + 2k\\pi\\}",
                solution.steps().get(1).latex());
    }

    @Test
    void leavesOtherTrigonometricEquationsUnsolved() {
        for (final String text : List.of("sin(x^2) = 1/2", "sec(x) = 2", "sin(x) = x", "sin(e^x) = 1/2", "cot(x) = 1")) {
            assertThrows(UnsupportedOperationException.class, () -> solve(text), text);
        }
    }

    @Test
    void listsManyRootsOfAFastAngleQuickly() {
        final RealSet roots = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> solve("sin(1000x) = 1/2").rootsIn(Range.closed(0, 100)));
        // two roots in each turn of length 2π/1000 over [0, 100]
        assertEquals(31832, roots.getIntervals().size());
    }
}
