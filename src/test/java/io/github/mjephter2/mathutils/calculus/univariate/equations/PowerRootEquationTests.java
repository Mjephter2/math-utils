package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for a power of x times a root of a power of x equal to a number, a·x^k·ⁿ√(x^m) = c: both
 * sides are raised to the nth power, every solution is kept for an odd n, and for an even n only
 * those that make the original equation true.
 */
class PowerRootEquationTests {

    private static String solved(final String text) {
        return Functions.parseEquation(text).solve().toString();
    }

    private static List<Step> steps(final String text) {
        return Functions.solveEquationWithSteps(text).steps();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x x^(1/3) = 16; {-8, 8}",
            "x^(1/3) x = 16; {-8, 8}",
            "x x^(1/3) = 2; {-2^(3/4), 2^(3/4)}",
            "x x^(1/3) = -1; ∅",
            "x^2 x^(1/3) = -128; {-8}",
            "x^2 x^(1/3) = -32; {-2^(15/7)}",
            "x^2 x^(1/3) = 128; {8}",
            "x^2 x^(2/3) = 2; {-2^(3/8), 2^(3/8)}",
            "3x x^(1/3) + 1 = 49; {-8, 8}",
            "49 = 3x x^(1/3) + 1; {-8, 8}",
            "x x^(1/5) = 64; {-32, 32}",
            "x x^(1/3) = 1/16; {-1/8, 1/8}",
            "x^4 x^(1/3) = 1/4; {(1/2)^(6/13)}",
            "x x^(1/3) = 0.1 + 0.2; {-(3/10)^(3/4), (3/10)^(3/4)}"})
    void oddRootsKeepEverySolution(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x sqrt(x) = 2; {2^(2/3)}",
            "x sqrt(x) = 8; {4}",
            "x x^(3/2) = 4; {2^(4/5)}",
            "x sqrt(x) = -2; ∅",
            "x x^(1/4) = 32; {16}",
            "x x^(1/4) = -32; ∅",
            "x^2 x^(1/4) = 512; {16}",
            "x^3 x^(1/4) = -1; ∅",
            "x (x^2)^(1/4) = 4; {2^(4/3)}",
            "x (x^2)^(1/4) = -4; {-2^(4/3)}",
            "x^2 (x^2)^(1/4) = 32; {-4, 4}"})
    void evenRootsKeepTheSolutionsThatSolveTheOriginal(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @Test
    void numbersWhoseRaisedPowerIsHugeAreSolvedWithoutRaisingThem() {
        final EquationSolution solution = Functions.parseEquation("x x^(1/3) = 10^200").solve();
        assertEquals(2, solution.roots().size());
        solution.roots().keySet().forEach(root -> assertEquals(1e150, Math.abs(root), 1e138));
        assertTrue(Functions.parseEquation("x sqrt(x) = -10^200").solve().roots().isEmpty());
        assertTrue(Functions.parseEquation("x^2 x^(1/3) = -10^200").solve().roots().keySet().stream()
                .allMatch(root -> root < 0));
        // only the isolated equation is shown, as the raised number has too many digits to write
        assertEquals(List.of("equation.isolate"), steps("x x^(1/3) = 10^200").stream().map(Step::rule).toList());
    }

    @Test
    void numbersNotKnownExactlyGiveSolutionsAsDecimals() {
        final EquationSolution solution = Functions.parseEquation("x x^(1/3) = pi").solve();
        assertEquals(2, solution.roots().size());
        solution.roots().keySet().forEach(root -> assertEquals(Math.pow(Math.PI, 0.75), Math.abs(root), 1e-12));
        assertTrue(solution.exactValues().isEmpty());
    }

    @Test
    void largePowersAndRootsAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final EquationSolution solution = Functions.parseEquation("x^50 x^(1/99) = 2").solve();
            assertEquals(1, solution.roots().size());
            assertEquals(Math.pow(2, 99.0 / 4951), solution.roots().keySet().iterator().next(), 1e-12);
            assertEquals("{1}", solved("x^40 x^(1/97) = 1"));
        });
    }

    @Test
    void oddRootStepsRaiseBothSides() {
        final List<Step> steps = steps("3x x^(1/3) + 1 = 49");
        assertEquals(List.of("equation.isolate", "rootEquation.raiseOdd"), steps.stream().map(Step::rule).toList());
        assertEquals("x \\sqrt[3]{x} = 16", steps.get(0).latex());
        assertEquals("x^{4} = 4096", steps.get(1).latex());
        assertEquals(Map.of("index", "3"), steps.get(1).values());
    }

    @Test
    void evenRootStepsRaiseBothSidesAndKeepTheSolutionsThatSolveTheOriginal() {
        final List<Step> square = steps("x sqrt(x) = 2");
        assertEquals(List.of("equation.isolate", "rootEquation.raiseEven", "powerRootEquation.solutions"),
                square.stream().map(Step::rule).toList());
        assertEquals("x \\sqrt{x} = 2", square.get(0).latex());
        assertEquals("x^{3} = 4", square.get(1).latex());
        assertEquals("x \\in \\{2^{\\frac{2}{3}}\\}", square.get(2).latex());
        final List<Step> fourth = steps("x^2 x^(1/4) = -1");
        assertEquals("x^{2} \\sqrt[4]{x} = -1", fourth.get(0).latex());
        assertEquals("x^{9} = 1", fourth.get(1).latex());
        assertEquals("x \\in \\varnothing", fourth.get(2).latex());
    }

    @Test
    void otherProductsAreNotRaised() {
        // a polynomial of two terms, a root of a sum, a root of x times a number, and two roots
        for (final String equation : List.of("(x^2 + 1) x^(1/3) = 2", "x (x + 1)^(1/3) = 2", "x (2x)^(1/3) = 2",
                "x^(1/3) x^(1/5) = 2", "sin(x) x^(1/3) = 2")) {
            assertThrows(UnsupportedOperationException.class, () -> solved(equation), equation);
        }
    }
}
