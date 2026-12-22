package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that a logarithm equal to a fraction, with a body of degree 1, gives its root as an exact
 * power such as e² or (e³ - 1)/2, and that its steps show that power.
 */
class LogPowerRootsTests {

    private static List<Step> steps(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        return LogEquation.builder().leftSide((LogFunction) equation.getLeftSide())
                .rightSide(equation.getRightSide()).build().solveWithSteps().steps();
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x) = 2; {e^2}",
            "ln(2x + 1) = 3; {(e^3 - 1)/2}",
            "ln(x) = -1; {e^(-1)}",
            "ln(1 - x) = 0.5; {1 - e^(1/2)}",
            "ln(-3x) = 2; {-e^2/3}",
            "ln(x + 1) = 1/3; {e^(1/3) - 1}",
            "log(x) = 1/3; {10^(1/3)}",
            "log(x) = 1/2; {√10}",
            "log(1 - x) = 1/2; {1 - √10}",
            "log(x) = 2; {100}",
            "ln(x) = ln(4); {4}",
            "ln(x) = 0; {1}",
            "ln(x) = 1; {e}",
            "log(x) = 2/3; {10^(2/3)}",
            "log(8x) = 1/3; {10^(1/3)/8}"})
    void answersAreExactPowers(final String equation, final String expected) {
        assertEquals(expected, Functions.parseEquation(equation).solve().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x)^3 = 2; {e^(2^(1/3))}",
            "ln(x)^3 = -2; {e^(-2^(1/3))}",
            "ln(x)^3 = 16; {e^(2^(4/3))}",
            "ln(x)^5 = 3; {e^(3^(1/5))}",
            "log(x)^3 = 2; {10^(2^(1/3))}",
            "ln(2x + 1)^3 = 2; {(e^(2^(1/3)) - 1)/2}",
            "ln(x^3)^3 = 2; {e^(2^(1/3)/3)}",
            "ln(x^2)^3 = 2; {-e^(2^(1/3)/2), e^(2^(1/3)/2)}",
            "ln(8x^3)^3 = 2; {e^(2^(1/3)/3)/2}"})
    void powersOfALogarithmGiveAPowerOfAPower(final String equation, final String expected) {
        final EquationSolution solution = Functions.parseEquation(equation).solve();
        assertEquals(expected, solution.toString());
        final GeneralEquation parsed = Functions.parseEquation(equation);
        solution.exactValues().forEach((root, exact) -> {
            assertEquals(root, exact.doubleValue(), 1e-9 * Math.abs(root));
            assertEquals(0, parsed.getLeftSide().evaluate(root) - parsed.getRightSide().evaluate(root), 1e-9);
        });
    }

    @Test
    void stepsShowThePowerOfAPower() {
        final List<Step> steps = Functions.solveEquationWithSteps("ln(x)^3 = 2").steps();
        assertEquals("u \\in \\{2^{\\frac{1}{3}}\\}, \\quad x \\in \\{e^{2^{\\frac{1}{3}}}\\}", steps.get(steps.size() - 1).latex());
    }

    @Test
    void theExactPowerIsTheDoubleRoot() {
        final EquationSolution solution = Functions.parseEquation("ln(2x + 1) = 3").solve();
        final double root = (Math.exp(3) - 1) / 2;
        assertEquals(List.of(root), List.copyOf(solution.roots().keySet()));
        assertEquals(ExactPower.exp(ExactNumber.of(3)).toString(),
                ((ExactPower) solution.exactValues().get(root)).multiply(ExactNumber.of(2)).toString().replace(" - 1", ""));
        assertTrue(solution.exactRoots().isEmpty());
    }

    @Test
    void aSquareRootPowerIsAlsoAnExactRoot() {
        final EquationSolution solution = Functions.parseEquation("log(x) = 1/2").solve();
        assertEquals(ExactNumber.of(10).sqrt().orElseThrow(), solution.exactRoots().get(Math.sqrt(10)));
    }

    @Test
    void theStepsShowThePower() {
        final List<Step> steps = steps("ln(2x + 1) = 3");
        assertEquals(Step.of("logEquation.undoLog", "2x + 1 = e^{3} \\approx 20.0855",
                values("base", "e", "exponent", "3", "power", "about 20.0855")), steps.get(0));
        assertEquals(new Step("logEquation.solveBodies", "x \\in \\{\\frac{e^{3} - 1}{2}\\}", Map.of(), List.of(
                Step.of("linear.moveConstant", "2x = e^{3} - 1", Map.of("c", "1")),
                Step.of("linear.divide", "x = \\frac{e^{3} - 1}{2}", Map.of("a", "2")))), steps.get(1));
        assertEquals(Step.of("logEquation.checkKept", "x = \\frac{e^{3} - 1}{2} \\approx 9.5428: \\quad \\ln\\left(e^{3}\\right) = 3",
                values("variable", "x", "candidate", "(e^3 - 1)/2 ≈ 9.5428", "check", "ln(e^3) = 3")), steps.get(2));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{\\frac{e^{3} - 1}{2}\\}"), steps.get(3));
        assertEquals(4, steps.size());
    }

    @Test
    void aNegativeConstantIsAddedToBothSides() {
        final List<Step> steps = steps("ln(x - 1) = 2");
        assertEquals(List.of(Step.of("linear.addConstant", "x = e^{2} + 1", Map.of("c", "1"))),
                steps.get(1).substeps());
        assertEquals("{e^2 + 1}", Functions.parseEquation("ln(x - 1) = 2").solve().toString());
    }

    @Test
    void aBodyThatIsTheVariableNeedsNoSubsteps() {
        final List<Step> steps = steps("ln(x) = 2");
        assertEquals(Step.of("logEquation.solveBodies", "x \\in \\{e^{2}\\}"), steps.get(1));
        assertEquals(Step.of("logEquation.checkKept", "x = e^{2} \\approx 7.3891: \\quad \\ln\\left(e^{2}\\right) = 2",
                values("variable", "x", "candidate", "e^2 ≈ 7.3891", "check", "ln(e^2) = 2")), steps.get(2));
    }

    @Test
    void aSquareRootPowerIsShownExactlyInTheUndoStep() {
        final List<Step> steps = steps("log(1 - x) = 1/2");
        assertEquals(Step.of("logEquation.undoLog", "-x + 1 = 10^{0.5} = \\sqrt{10}",
                values("base", "10", "exponent", "0.5", "power", "√10")), steps.get(0));
        assertEquals(List.of(Step.of("linear.moveConstant", "-x = -1 + \\sqrt{10}", Map.of("c", "1")),
                Step.of("linear.divide", "x = 1 - \\sqrt{10}", Map.of("a", "-1"))), steps.get(1).substeps());
    }

    @Test
    void aBodyOfDegreeTwoWithMoreThanOneTermStaysDecimal() {
        assertEquals("{-1.3108324944320862, 1.3108324944320862}", Functions.parseEquation("ln(x^2 + 1) = 1").solve().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x) = 1.532088886237956; 4.62783375090951",
            "ln(x^2) = 1.532088886237956; 2.151240049578268",
            "ln(x + 1) = 1.532088886237956; 3.62783375090951"})
    void aPowerKnownOnlyAsADecimalIsNotWrittenAsAFraction(final String equation, final String largest) {
        final EquationSolution solution = Functions.parseEquation(equation).solve();
        assertTrue(solution.exactValues().isEmpty(), solution.toString());
        assertEquals(Double.parseDouble(largest), solution.roots().keySet().stream().mapToDouble(Double::doubleValue).max().orElseThrow(), 1e-12);
        assertTrue(steps(equation).stream().noneMatch(step -> step.latex().contains("\\frac")), equation);
    }

    @Test
    void aPowerNextToAFractionIsThatFraction() {
        // e^(ln 2.5) and 10^(log 17), worked out with doubles, are within a rounding error of 5/2 and 17
        assertEquals("{5/2}", Functions.parseEquation("ln(x) = 0.9162907318741551").solve().toString());
        assertEquals("{17}", Functions.parseEquation("log(x) = 1.2304489213782739").solve().toString());
    }

    @Test
    void aLargeWholeExponentGivesAWholeNumber() {
        final EquationSolution solution = Functions.parseEquation("log(x) = 100").solve();
        assertEquals("{1" + "0".repeat(100) + "}", solution.toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(pi x) = 2; {2.3520096058562596}",
            "ln(x + pi) = 2; {4.247463445340856}",
            "ln(x) = ln(pi - x); {1.5707963267948966}"})
    void aBodyWithACoefficientThatIsNoFractionStaysDecimal(final String equation, final String expected) {
        assertEquals(expected, Functions.parseEquation(equation).solve().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "ln(x) = ln(4); ln(4) = ln(4); \\ln\\left(4\\right) = \\ln\\left(4\\right)",
            "ln(x) = ln(2.5); ln(5/2) = ln(5/2); \\ln\\left(\\frac{5}{2}\\right) = \\ln\\left(\\frac{5}{2}\\right)",
            "log(x) = 1/2; log(√10) = 1/2; \\log\\left(\\sqrt{10}\\right) = \\frac{1}{2}",
            "ln(x) = ln(pi - x); ln(1.5708) ≈ ln(1.5708); \\ln\\left(1.5708\\right) \\approx \\ln\\left(1.5708\\right)"})
    void theCheckPutsTheCandidateIntoTheOriginalEquation(final String equation, final String check, final String latex) {
        final Step step = steps(equation).get(2);
        assertEquals("logEquation.checkKept", step.rule());
        assertEquals(check, step.values().get("check"));
        assertTrue(step.latex().endsWith(": \\quad " + latex), step.latex());
    }

    @Test
    void theCheckIsExplainedBySubstituting() {
        assertEquals("Check x = e^2 ≈ 7.3891 in the original equation: it gives ln(e^2) = 2, so it is a solution.",
                io.github.mjephter2.mathutils.steps.Explanations.of(steps("ln(x) = 2").get(2)));
    }

    @Test
    void aBaseThatIsNoWholeNumberIsWrittenAfterAnUnderscore() {
        final LogEquation equation = LogEquation.builder()
                .leftSide(LogFunction.builder().funcName("l").varName("x").base(2.5).body(
                        io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction
                                .from("x", "p", "x")).build())
                .rightSide(new io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction("c", 2))
                .build();
        assertEquals("log_2.5(25/4) = 2", equation.solveWithSteps().steps().get(2).values().get("check"));
    }
}
