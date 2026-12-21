package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for equations that are polynomials in one logarithm, such as ln(x)² - 3ln(x) + 2 = 0, and
 * for sums whose terms share a logarithm, such as ln(x)² + 2ln(x) = ln(x)·(ln(x) + 2), as they
 * come up when the slope of x·ln(x)² is set to 0.
 */
class LogPolynomialEquationTests {

    private static String solved(final String text) {
        return Functions.parseEquation(text).solve().toString();
    }

    private static String zerosOf(final UnivariateFunction function) {
        return GeneralEquation.builder().leftSide(function).rightSide(new ConstantFunction("z", 0)).build().solve()
                .toString();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x)^2 - 3ln(x) + 2 = 0; {e, e^2}",
            "ln(x)^2 = 4; {e^(-2), e^2}",
            "4 = ln(x)^2; {e^(-2), e^2}",
            "ln(x) ln(x) = 1; {e^(-1), e}",
            "2ln(x)^2 + ln(x) = 1; {e^(-1), e^(1/2)}",
            "ln(x)^4 - 5ln(x)^2 + 4 = 0; {e^(-2), e^(-1), e, e^2}",
            "ln(x)^3 = ln(x); {e^(-1), 1, e}",
            "ln(x)^2 - 2ln(x) + 1 = 0; {e (×2)}",
            "ln(x)^2 + 1 = 0; ∅",
            "log(x)^2 = 4; {1/100, 100}",
            "ln(x + 1)^2 = 1; {e^(-1) - 1, e - 1}",
            "ln(x^2)^2 = 4; {-e, -e^(-1), e^(-1), e}",
            "x^2 (1/x) (1/x) ln(x)^2 = 4; {e^(-2), e^2}"})
    void polynomialsInALogarithmAreSolvedForTheLogarithmFirst(final String equation, final String solution) {
        assertEquals(solution, solved(equation));
    }

    @Test
    void valuesOfTheLogarithmThatAreNotFractionsGiveDecimals() {
        final EquationSolution solution = Functions.parseEquation("ln(x)^2 = 2").solve();
        assertEquals(2, solution.roots().size());
        assertTrue(solution.exactValues().isEmpty());
        solution.roots().keySet().forEach(root -> assertEquals(2, Math.pow(Math.log(root), 2), 1e-12));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ln(x)^2 + x = 1", "ln(x)^2 = ln(x) x", "ln(sin(x))^2 + 1 = 0", "ln(x)^2 = ln(2x)",
            "ln(x)^2 + log(x)^2 = 1", "ln(x)^2 = sin(x)"})
    void otherSumsWithLogarithmsAreNotSolvedThisWay(final String equation) {
        assertThrows(UnsupportedOperationException.class, () -> solved(equation), equation);
    }

    @Test
    void sidesWithoutALogarithmOrWithOtherFunctionsAreNotPolynomialsInALogarithm() {
        final UnivariateFunction square = Functions.parseUnivariate("ln(x)^2");
        assertTrue(LogPolynomialEquation.of(new ConstantFunction("a", 1), new ConstantFunction("b", 2), "x").isEmpty());
        assertTrue(LogPolynomialEquation.of(square, Functions.parseUnivariate("sin(x)"), "x").isEmpty());
        assertTrue(LogPolynomialEquation.of(Functions.parseUnivariate("sin(x)"), square, "x").isEmpty());
        assertTrue(LogPolynomialEquation.of(square, new ConstantFunction("b", 2), "x").isPresent());
    }

    @Test
    void aSingleLogarithmIsStillSolvedAsALogarithmEquation() {
        final List<String> rules = Functions.solveEquationWithSteps("ln(x) - 2 = 0").steps().stream().map(Step::rule).toList();
        assertEquals("equation.isolate", rules.get(0));
        assertEquals("logEquation.undoLog", rules.get(1));
    }

    @Test
    void stepsWriteTheLogarithmAsAnUnknownAndSolveForIt() {
        final List<Step> steps = Functions.solveEquationWithSteps("ln(x)^2 - 3ln(x) + 2 = 0").steps();
        assertEquals("logPolynomial.substitute", steps.get(0).rule());
        assertEquals("u = \\ln\\left(x\\right): \\quad u^{2} - 3u + 2 = 0", steps.get(0).latex());
        assertEquals(Map.of("unknown", "u"), steps.get(0).values());
        assertEquals("quadratic.coefficients", steps.get(1).rule());
        final Step last = steps.get(steps.size() - 1);
        assertEquals("logPolynomial.solutions", last.rule());
        assertEquals("u \\in \\{1, 2\\}, \\quad x \\in \\{e, e^{2}\\}", last.latex());
        // a cubic has no steps of its own between the two
        final List<Step> cubic = Functions.solveEquationWithSteps("ln(x)^3 = ln(x)").steps();
        assertEquals(List.of("logPolynomial.substitute", "logPolynomial.solutions"), cubic.stream().map(Step::rule).toList());
        assertEquals("u = \\log\\left(x\\right): \\quad u^{2} - 4 = 0",
                Functions.solveEquationWithSteps("log(x)^2 = 4").steps().get(0).latex());
        assertEquals("u \\in \\varnothing, \\quad x \\in \\varnothing",
                Functions.solveEquationWithSteps("ln(x)^2 + 1 = 0").steps().get(4).latex());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x ln(x)^2; {e^(-2), 1}",
            "x ln(x)^3; {e^(-3), 1 (×2)}",
            "x^(1/3) ln(x)^2; {e^(-6), 1}",
            "x^2 ln(x)^2; {e^(-1), 1}",
            "ln(x)^2 - ln(x); {e^(1/2)}",
            "ln(x)^2; {1}"})
    void slopesOfPowersTimesPowersOfALogarithmAreZeroWhereExpected(final String function, final String zeros) {
        assertEquals(zeros, zerosOf(Functions.parseUnivariate(function).derivative()));
    }

    @Test
    void bendsOfPowersTimesLogarithmsAreFoundToo() {
        assertEquals("{e^(-1)}", zerosOf(Functions.parseUnivariate("x ln(x)^2").derivative().derivative()));
        assertEquals("{e}", zerosOf(Functions.parseUnivariate("ln(x)^2").derivative().derivative()));
        // u² + 3u - 1 = 0 for x²·ln(x)²: the values of ln(x) are not fractions, so x is a decimal
        final EquationSolution bends = GeneralEquation.builder()
                .leftSide(Functions.parseUnivariate("x^2 ln(x)^2").derivative().derivative())
                .rightSide(new ConstantFunction("z", 0)).build().solve();
        assertEquals(2, bends.roots().size());
        bends.roots().keySet().forEach(x -> {
            final double u = Math.log(x);
            assertEquals(0, u * u + 3 * u + 1, 1e-9);
        });
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x ln(x)^2; [0, ∞)",
            "x^(1/3) ln(x)^2; [0, ∞)",
            "sqrt(x) ln(x)^2; [0, ∞)",
            "x^2 ln(x)^2; [0, ∞)",
            "ln(x)^2 - ln(x); [-1/4, ∞)"})
    void rangesOfPowersTimesPowersOfALogarithmAreExact(final String function, final String range) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        assertEquals(range, f.getRange().toString(f.exactRangeValues()));
    }

    @Test
    void highPowersOfALogarithmAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("{e^(-1), e}", solved("ln(x)^20 = 1"));
            assertEquals("{e^(-1), 1, e}", solved("ln(x)^41 = ln(x)"));
            assertEquals("{e^(-50), 1 (×49)}", zerosOf(Functions.parseUnivariate("x ln(x)^50").derivative()));
        });
    }
}
