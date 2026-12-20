package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that a logarithm of a·xⁿ equal to a fraction gives its roots exactly, as the n-th root of
 * the power: ln(x²) = 1 gives ±e^(1/2).
 */
class LogMonomialRootsTests {

    private static List<Step> steps(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        return LogEquation.builder().leftSide((LogFunction) equation.getLeftSide())
                .rightSide(equation.getRightSide()).build().solveWithSteps().steps();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x^2) = 1; {-e^(1/2), e^(1/2)}",
            "ln(4x^2) = 2; {-e/2, e/2}",
            "ln(x^3) = 2; {e^(2/3)}",
            "ln(-8x^3) = 1; {-e^(1/3)/2}",
            "ln(x^4) = ln(3); {-3^(1/4), 3^(1/4)}",
            "log(x^2) = 1; {-√10, √10}",
            "log(x^2) = 1/2; {-10^(1/4), 10^(1/4)}",
            "ln(x^2) = ln(4); {-2, 2}",
            "ln(x^2) = 0; {-1, 1}",
            "ln(x^2/9) = 2; {-3e, 3e}",
            "ln(-x^2) = 1; ∅",
            "ln(2x^2) = 1; {-1.165821990798562, 1.165821990798562}",
            "ln(x^2 + 1) = 1; {-1.3108324944320862, 1.3108324944320862}",
            "ln(pi x^2) = 1; {-0.9301913671026328, 0.9301913671026328}",
            "ln(x^2) = pi; {-4.810477380965351, 4.810477380965351}"})
    void answersAreExactRoots(final String equation, final String expected) {
        assertEquals(expected, Functions.parseEquation(equation).solve().toString());
    }

    @Test
    void anEvenPowerTakesBothRoots() {
        final List<Step> steps = steps("ln(4x^2) = 2");
        assertEquals(new Step("logEquation.solveBodies", "x \\in \\{-\\frac{e}{2}, \\frac{e}{2}\\}", Map.of(), List.of(
                Step.of("linear.divide", "x^{2} = \\frac{e^{2}}{4}", Map.of("a", "4")),
                Step.of("power.evenRoot", "x = \\pm \\frac{e}{2}", Map.of("root", "square root")))), steps.get(1));
        assertEquals("Take the square root of both sides. An even power hides the sign, so both the positive and"
                + " the negative root are solutions.", Explanations.of(steps.get(1).substeps().get(1)));
        assertEquals("ln(e^2) = 2", steps.get(2).values().get("check"));
        assertEquals("x \\in \\{-\\frac{e}{2}, \\frac{e}{2}\\}", steps.get(4).latex());
    }

    @Test
    void anOddPowerTakesOneRoot() {
        assertEquals(List.of(Step.of("power.oddRoot", "x = e^{\\frac{2}{3}}", Map.of("root", "cube root"))),
                steps("ln(x^3) = 2").get(1).substeps());
        assertEquals("Take the cube root of both sides.",
                Explanations.of(steps("ln(x^3) = 2").get(1).substeps().get(0)));
    }

    @Test
    void aHigherPowerNamesItsRoot() {
        assertEquals(Step.of("power.evenRoot", "x = \\pm 3^{\\frac{1}{4}}", Map.of("root", "4th root")),
                steps("ln(x^4) = ln(3)").get(1).substeps().get(0));
    }

    @Test
    void aVeryHighPowerIsSolvedQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> assertEquals("{-e^(1/50), e^(1/50)}",
                Functions.parseEquation("ln(x^100) = 2").solve().toString()));
    }
}
