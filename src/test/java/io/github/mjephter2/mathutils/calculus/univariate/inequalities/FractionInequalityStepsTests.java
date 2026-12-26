package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link GeneralInequality#solveWithSteps()}.
 */
class FractionInequalityStepsTests {

    private static List<Step> steps(final String inequality) {
        return Functions.parseInequality(inequality).solveWithSteps().steps();
    }

    private static List<String> rules(final String inequality) {
        return steps(inequality).stream().map(Step::rule).toList();
    }

    private static Map<String, String> test(final String interval, final String point, final String left, final String right) {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("variable", "x");
        values.put("interval", interval);
        values.put("point", point);
        values.put("left", left);
        values.put("right", right);
        return values;
    }

    @Test
    void theZerosOfTheDenominatorAndWhereTheSidesAreEqualBoundTheIntervalsTested() {
        final List<Step> steps = steps("(x - 1)/(x + 2) <= 0");
        assertEquals(List.of(
                Step.of("inequality.denominatorZeros", "x + 2 = 0 \\iff x \\in \\{-2\\}", Map.of("zeros", "-2")),
                new Step("inequality.sidesEqual", "\\frac{x - 1}{x + 2} = 0 \\iff x \\in \\{1\\}", Map.of("roots", "1"),
                        Functions.parseEquation("(x - 1)/(x + 2) = 0").solveWithSteps().steps()),
                Step.of("inequality.sidesDropped", "x = -3: \\quad 4 > 0", test("(-∞, -2)", "-3", "4", "0")),
                Step.of("inequality.sidesKept", "x = 0: \\quad -\\frac{1}{2} \\le 0", test("(-2, 1)", "0", "-1/2", "0")),
                Step.of("inequality.sidesDropped", "x = 2: \\quad \\frac{1}{4} > 0", test("(1, ∞)", "2", "1/4", "0")),
                Step.of("inequality.equalKept", "x \\in \\{1\\}"),
                Step.of("inequality.interval", "x \\in (-2, 1]")), steps);
        assertTrue(steps.get(1).hasSubsteps());
    }

    @Test
    void theExplanationOfATestNamesBothValues() {
        assertEquals("Test x = 0 in (-2, 1): the left side is -1/2 and the right side is 0, which satisfies the "
                + "inequality, so this interval is part of the solution.",
                Explanations.of(steps("(x - 1)/(x + 2) <= 0").get(3)));
    }

    @Test
    void exactPointsAreListedInOrder() {
        final List<Step> steps = steps("1/x < x/2");
        assertEquals(Map.of("roots", "-√2, √2"), steps.get(1).values());
        assertEquals("(-√2, 0)", steps.get(3).values().get("interval"));
        assertEquals(Step.of("inequality.equalDropped", "x \\notin \\{-\\sqrt{2}, \\sqrt{2}\\}"), steps.get(6));
        assertEquals(Step.of("inequality.interval", "x \\in (-\\sqrt{2}, 0) \\cup (\\sqrt{2}, \\infty)"), steps.get(7));
    }

    @Test
    void eachDenominatorHasOneStep() {
        assertEquals(List.of("inequality.denominatorZeros", "inequality.denominatorZeros"),
                rules("1/x + 1/(x + 1) < 1/x + 2").subList(0, 2));
        assertEquals("inequality.sidesEqual", rules("1/x + 1/(x + 1) < 1/x + 2").get(2));
    }

    @Test
    void sidesThatAreNeverEqualGiveNoStepAboutEqualPoints() {
        final List<Step> steps = steps("1/(y^2 + 1) > 0");
        assertEquals(List.of("inequality.denominatorNeverZero", "inequality.sidesNeverEqual", "inequality.sidesKept",
                "inequality.interval"), steps.stream().map(Step::rule).toList());
        assertEquals("y^{2} + 1 \\ne 0", steps.get(0).latex());
        assertEquals("\\frac{1}{y^{2} + 1} \\ne 0", steps.get(1).latex());
        assertEquals("(-∞, ∞)", steps.get(2).values().get("interval"));
        assertEquals("y \\in \\mathbb{R}", steps.get(3).latex());
    }

    @Test
    void sidesThatAreAlwaysEqualAreNotTested() {
        final List<Step> kept = steps("1/x >= 1/x");
        assertEquals(List.of("inequality.denominatorZeros", "inequality.sidesAlwaysEqual", "inequality.equalKept",
                "inequality.interval"), kept.stream().map(Step::rule).toList());
        assertEquals("x \\in (-\\infty, 0) \\cup (0, \\infty)", kept.get(2).latex());
        final List<Step> dropped = steps("1/x > 1/x");
        assertEquals(Step.of("inequality.equalDropped", "x \\notin (-\\infty, 0) \\cup (0, \\infty)"), dropped.get(2));
        assertEquals(Step.of("inequality.interval", "x \\in \\varnothing"), dropped.get(3));
    }

    @Test
    void aDenominatorThatIsAlwaysZeroIsTheOnlyStep() {
        assertEquals(List.of(Step.of("inequality.undefinedEverywhere", "x \\in \\varnothing")), steps("1/(x - x) > 0"));
    }

    @Test
    void termsMultipliedByZeroAreLeftOutFirst() {
        final List<Step> steps = steps("0*ln(x) + 1/x < 1");
        assertEquals(Step.of("inequality.zeroTerms", "\\frac{1}{x} < 1"), steps.get(0));
        assertEquals("x \\in (-\\infty, 0) \\cup (1, \\infty)", steps.get(steps.size() - 2).latex());
        assertEquals(Step.of("inequality.whereDefined", "x \\in (1, \\infty)"), steps.get(steps.size() - 1));
    }

    @Test
    void longValuesAreRounded() {
        final List<Step> steps = steps("1/(x^5 - x - 1) < pi");
        final Step first = steps.get(2);
        assertEquals("3.1416", first.values().get("right"));
        assertTrue(steps.stream().filter(step -> step.values().containsKey("left"))
                .allMatch(step -> step.values().get("left").length() <= 12));
        assertTrue(first.values().get("interval").startsWith("(-∞, 1.16730397"));
        assertTrue(steps.get(0).latex().startsWith("x^{5} - x - 1 = 0 \\iff x \\in \\{1.16730397"));
    }

    @Test
    void aDenominatorThatIsANumberHasNoStep() {
        final GeneralInequality inequality = GeneralInequality.builder()
                .leftSide(RationalFunction.builder().funcName("f").varName("x").numerator(Functions.parseUnivariate("1/x"))
                        .denominator(new ConstantFunction("c", 2)).build())
                .rightSide(Functions.parseUnivariate("x")).type(InequalityType.LESS_THAN).build();
        final List<Step> steps = inequality.solveWithSteps().steps();
        assertEquals(Map.of("zeros", "0"), steps.get(0).values());
        assertEquals("inequality.sidesEqual", steps.get(1).rule());
    }

    @Test
    void twoNumbersAreComparedInX() {
        final Solution<RealSet> solution = GeneralInequality.builder().leftSide(new ConstantFunction("a", 1))
                .rightSide(new ConstantFunction("b", 2)).type(InequalityType.LESS_THAN).build().solveWithSteps();
        assertEquals("x \\in \\mathbb{R}", solution.steps().get(solution.steps().size() - 1).latex());
    }

    @Test
    void polynomialsKeepTheirOwnSteps() {
        assertEquals("inequality.roots", rules("x^2 - 4 < 0").get(0));
        assertEquals("inequality.collect", rules("2x + 1 < 5").get(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"(x - 1)/(x + 2) <= 0", "1/x < x/2", "x > 1/x", "x/x > 1", "1/(x - x) > 0", "0*ln(x) + 1/x < 1",
        "2/x + 3/(x + 1) >= 1", "x^2 < 2"})
    void theResultIsTheOneOfSolve(final String text) {
        final GeneralInequality inequality = Functions.parseInequality(text);
        assertEquals(inequality.solve(), inequality.solveWithSteps().result());
        assertFalse(inequality.solveWithSteps().steps().isEmpty());
    }

    @Test
    void otherFunctionsAreNotSolved() {
        final GeneralInequality inequality = Functions.parseInequality("sqrt(x) > 1");
        assertThrows(UnsupportedOperationException.class, inequality::solveWithSteps);
    }
}
