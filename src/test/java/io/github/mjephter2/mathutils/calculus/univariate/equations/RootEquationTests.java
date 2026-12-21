package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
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

/**
 * Tests for equations with a cube root or another nth root (n &ge; 3) of a polynomial: both sides are
 * raised to the nth power, every solution is kept for an odd root, and for an even root only those
 * where the side without the root is 0 or more.
 */
class RootEquationTests {

    private static String solved(final String text) {
        return Functions.parseEquation(text).solve().toString();
    }

    private static List<String> rules(final String text) {
        return Functions.solveEquationWithSteps(text).steps().stream().map(Step::rule).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/3) = 2; {8}",
            "x^(1/3) = -2; {-8}",
            "2 = x^(1/3); {8}",
            "x^(1/3) - 2 = 0; {8}",
            "3x^(1/3) + 1 = 7; {8}",
            "(x + 1)^(1/5) = 2; {31}",
            "x^(2/3) = 4; {-8, 8}",
            "x^(1/3) = x; {-1, 0, 1}",
            "(x^2 - 2)^(1/3) = x^(1/3); {-1, 2}",
            "x^(1/3) = 1/2; {1/8}",
            "(x^3 + x)^(1/3) = x; {0}",
            "x^(1/3) = 0; {0}",
            "(5/3)x^(2/3) - 5 = 0; {-3√3, 3√3}",
            "x^(1/3) = 0.1 + 0.2; {27/1000}"})
    void oddRootsKeepEverySolution(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/4) = 2; {16}",
            "x^(1/4) = -2; ∅",
            "x^(1/4) = x; {0, 1}",
            "(x^2 - 2)^(1/4) = (x)^(1/4); {2}",
            "(2x)^(1/6) = (x + 1)^(1/6); {1}"})
    void evenRootsKeepOnlySolutionsWhereTheOtherSideIsNotNegative(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @Test
    void solutionsKnownOnlyApproximatelyAreCheckedByValue() {
        // x⁵ - x - 1 = 0 has one real root, about 1.1673, known only approximately, where x ≥ 0
        final EquationSolution kept = Functions.parseEquation("(x + 1)^(1/4) = x^(5/4)").solve();
        assertEquals(1, kept.roots().size());
        assertEquals(1.1673039782614187, kept.roots().keySet().iterator().next(), 1e-12);
        // x⁵ - x + 1 = 0 has one real root, about -1.1673, where the right side x is below 0
        assertEquals("∅", solved("(x^5 + x^4 - x + 1)^(1/4) = x"));
        // a number known only approximately is raised as it is
        final double cube = Functions.parseEquation("x^(1/3) = pi").solve().roots().keySet().iterator().next();
        assertEquals(Math.PI * Math.PI * Math.PI, cube, 1e-12);
    }

    @Test
    void aRaisedEquationThatAlwaysHoldsGivesWhereTheOriginalHolds() {
        assertEquals("[0.0, ∞)", solved("(x^4)^(1/4) = x"));
        assertEquals("(-∞, ∞)", solved("(x^3)^(1/3) = x"));
        assertEquals(List.of("rootEquation.raiseEven", "rootEquation.identity"), rules("(x^4)^(1/4) = x"));
        assertEquals(List.of("rootEquation.raiseOdd", "rootEquation.identity"), rules("(x^3)^(1/3) = x"));
    }

    @Test
    void stepsRaiseBothSidesThenSolveThePolynomial() {
        final List<Step> steps = Functions.solveEquationWithSteps("x^(1/3) - 2 = 0").steps();
        assertEquals(Step.of("equation.isolate", "\\sqrt[3]{x} = 2"), steps.get(0));
        assertEquals(Step.of("rootEquation.raiseOdd", "x = 8", Map.of("index", "3")), steps.get(1));
        assertEquals("linear.addConstant", steps.get(steps.size() - 1).rule());
    }

    @Test
    void stepsOfAnEvenRootEndWithTheSolutionsKept() {
        final List<Step> steps = Functions.solveEquationWithSteps("x^(1/4) = -2").steps();
        assertEquals(Step.of("rootEquation.raiseEven", "x = 16", Map.of("index", "4")), steps.get(0));
        assertEquals(Step.of("rootEquation.solutions", "x \\in \\varnothing"), steps.get(steps.size() - 1));
        assertEquals(Step.of("rootEquation.solutions", "x \\in \\{0, 1\\}"),
                Functions.solveEquationWithSteps("x^(1/4) = x").steps().get(1));
    }

    @Test
    void rootsOfOtherBodiesAndDifferentRootsAreNotSolved() {
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("sin(x)^(1/3) = 1").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x^(1/3) = x^(1/5)").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x^(1/3) = ln(x)").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x^(1/3) = e^x").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("x^(1/3) = sin(x)^(1/3)").solve());
        assertThrows(UnsupportedOperationException.class, () -> Functions.parseEquation("(x + 3)^(1/4) = x^(1/2)").solve());
    }

    @Test
    void aRootBuiltDirectlyIsSolvedToo() {
        final UnivariateFunction root = RadicalFunction.builder().funcName("f").varName("t").rootIndex(7)
                .body(Functions.parseUnivariate("t")).build();
        assertEquals("{128}", GeneralEquation.builder().leftSide(new ConstantFunction("c", 2)).rightSide(root).build()
                .solve().toString());
    }

    @Test
    void largeRootsAndPowersAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final double root = Functions.parseEquation("x^(1/100) = 2").solve().roots().keySet().iterator().next();
            assertEquals(Math.pow(2, 100), root, 1e-12 * Math.pow(2, 100));
            assertEquals("{-1, 0, 1}", solved("x^(1/99) = x"));
        });
    }
}
