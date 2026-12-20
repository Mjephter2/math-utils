package io.github.mjephter2.mathutils.calculus.univariate.inequalities;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import io.github.mjephter2.mathutils.steps.Explanations;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PolynomialInequality#solveWithSteps()}.
 */
class PolynomialInequalityStepsTests {

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static Solution<RealSet> steps(final InequalityType type, final PolynomialFunction left,
                                          final PolynomialFunction right) {
        return new PolynomialInequality(type, left, right).solveWithSteps();
    }

    /** The values of a test step of a polynomial in x, in the order variable, interval, point, value. */
    private static Map<String, String> test(final String interval, final String point, final String value) {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("variable", "x");
        values.put("interval", interval);
        values.put("point", point);
        values.put("value", value);
        return values;
    }

    private static final Step ROOTS_OF_X_SQUARED_MINUS_4 = Step.of("inequality.roots",
            "x^{2} - 4 = 0 \\iff x \\in \\{-2, 2\\}", Map.of("roots", "-2, 2"));

    @Test
    void lessThanKeepsTheIntervalBetweenTheRoots() {
        assertEquals(List.of(
                ROOTS_OF_X_SQUARED_MINUS_4,
                Step.of("inequality.testDropped", "x = -3: \\quad 5 \\ge 0", test("(-∞, -2)", "-3", "5")),
                Step.of("inequality.testKept", "x = 0: \\quad -4 < 0", test("(-2, 2)", "0", "-4")),
                Step.of("inequality.testDropped", "x = 3: \\quad 5 \\ge 0", test("(2, ∞)", "3", "5")),
                Step.of("inequality.rootsDropped", "0 \\ge 0"),
                Step.of("inequality.interval", "x \\in (-2, 2)")),
                steps(InequalityType.LESS_THAN, polynomial(1, 0, -4), polynomial(0)).steps());
    }

    @Test
    void greaterThanOrEqualToKeepsTheOuterIntervalsAndTheRoots() {
        assertEquals(List.of(
                ROOTS_OF_X_SQUARED_MINUS_4,
                Step.of("inequality.testKept", "x = -3: \\quad 5 \\ge 0", test("(-∞, -2)", "-3", "5")),
                Step.of("inequality.testDropped", "x = 0: \\quad -4 < 0", test("(-2, 2)", "0", "-4")),
                Step.of("inequality.testKept", "x = 3: \\quad 5 \\ge 0", test("(2, ∞)", "3", "5")),
                Step.of("inequality.rootsKept", "0 \\ge 0"),
                Step.of("inequality.interval", "x \\in (-\\infty, -2] \\cup [2, \\infty)")),
                steps(InequalityType.GREATER_THAN_OR_EQUAL_TO, polynomial(1, 0, -4), polynomial(0)).steps());
    }

    @Test
    void notEqualToKeepsEveryIntervalButNotTheRoots() {
        final List<Step> steps = steps(InequalityType.NOT_EQUAL_TO, polynomial(1, 0, -4), polynomial(0)).steps();
        assertEquals(Step.of("inequality.testKept", "x = 0: \\quad -4 \\ne 0", test("(-2, 2)", "0", "-4")),
                steps.get(2));
        assertEquals(Step.of("inequality.rootsDropped", "0 = 0"), steps.get(4));
    }

    @Test
    void equalToKeepsOnlyTheRoots() {
        final List<Step> steps = steps(InequalityType.EQUAL_TO, polynomial(1, 0, -4), polynomial(0)).steps();
        assertEquals(Step.of("inequality.testDropped", "x = 0: \\quad -4 \\ne 0", test("(-2, 2)", "0", "-4")),
                steps.get(2));
        assertEquals(Step.of("inequality.rootsKept", "0 = 0"), steps.get(4));
    }

    @Test
    void aNonZeroRightSideIsMovedToTheLeftFirst() {
        final List<Step> steps = steps(InequalityType.LESS_THAN_OR_EQUAL_TO, polynomial(1, 0, 0), polynomial(4)).steps();
        assertEquals(Step.of("inequality.moveTermsLeft", "x^{2} - 4 \\le 0"), steps.get(0));
        assertEquals(ROOTS_OF_X_SQUARED_MINUS_4, steps.get(1));
        assertEquals(Step.of("inequality.interval", "x \\in [-2, 2]"), steps.get(steps.size() - 1));
    }

    @Test
    void aPolynomialWithoutRealRootsIsTestedOnceOnTheWholeLine() {
        assertEquals(List.of(
                Step.of("inequality.noRoots", "x^{2} + 1 \\ne 0"),
                Step.of("inequality.testKept", "x = 0: \\quad 1 > 0", test("(-∞, ∞)", "0", "1")),
                Step.of("inequality.interval", "x \\in \\mathbb{R}")),
                steps(InequalityType.GREATER_THAN, polynomial(1, 0, 1), polynomial(0)).steps());
        assertEquals(List.of(
                Step.of("inequality.noRoots", "x^{2} + 1 \\ne 0"),
                Step.of("inequality.testDropped", "x = 0: \\quad 1 \\ge 0", test("(-∞, ∞)", "0", "1")),
                Step.of("inequality.interval", "x \\in \\varnothing")),
                steps(InequalityType.LESS_THAN, polynomial(1, 0, 1), polynomial(0)).steps());
    }

    @Test
    void aDoubleRootSplitsTheLineInTwo() {
        assertEquals(List.of(
                Step.of("inequality.roots", "x^{2} - 2x + 1 = 0 \\iff x \\in \\{1\\}", Map.of("roots", "1")),
                Step.of("inequality.testDropped", "x = 0: \\quad 1 \\ge 0", test("(-∞, 1)", "0", "1")),
                Step.of("inequality.testDropped", "x = 2: \\quad 1 \\ge 0", test("(1, ∞)", "2", "1")),
                Step.of("inequality.rootsDropped", "0 \\ge 0"),
                Step.of("inequality.interval", "x \\in \\varnothing")),
                steps(InequalityType.LESS_THAN, polynomial(1, -2, 1), polynomial(0)).steps());
    }

    @Test
    void testPointsAreWholeNumbersBesideIrrationalRoots() {
        final List<Step> steps = steps(InequalityType.GREATER_THAN, polynomial(1, 0, -2), polynomial(0)).steps();
        assertEquals("-3", steps.get(1).values().get("point"));
        assertEquals("0", steps.get(2).values().get("point"));
        assertEquals("3", steps.get(3).values().get("point"));
    }

    @Test
    void aNarrowGapIsTestedAtItsMidpoint() {
        // Roots 0.25 and 0.75: no whole number lies in the middle half of the gap
        final List<Step> steps = steps(InequalityType.LESS_THAN, polynomial(1, -1, 0.1875), polynomial(0)).steps();
        assertEquals("inequality.testKept", steps.get(2).rule());
        assertEquals("0.5", steps.get(2).values().get("point"));
    }

    @Test
    void aCubicHasFourIntervalsToTest() {
        // (x + 1) x (x - 2) = x^3 - x^2 - 2x
        final Solution<RealSet> solution = steps(InequalityType.GREATER_THAN, polynomial(1, -1, -2, 0), polynomial(0));
        assertEquals(List.of("inequality.roots", "inequality.testDropped", "inequality.testKept",
                        "inequality.testDropped", "inequality.testKept", "inequality.rootsDropped", "inequality.interval"),
                solution.steps().stream().map(Step::rule).toList());
        assertEquals(Step.of("inequality.interval", "x \\in (-1, 0) \\cup (2, \\infty)"),
                solution.steps().get(6));
    }

    @Test
    void aLinearInequalityGivesTheLinearSteps() {
        final PolynomialFunction left = polynomial(3, 1);
        final PolynomialFunction right = polynomial(0, 0, 1);
        assertEquals(new LinearInequality(InequalityType.GREATER_THAN, left.subtract(right),
                        right.subtract(right)).solveWithSteps(),
                steps(InequalityType.GREATER_THAN, left, right));
    }

    @ParameterizedTest
    @EnumSource(InequalityType.class)
    void theResultIsTheSetSolveGives(final InequalityType type) {
        final PolynomialInequality inequality = new PolynomialInequality(type, polynomial(1, -1, -2, 0), polynomial(0));
        assertEquals(inequality.solve(), inequality.solveWithSteps().result());
    }

    @Test
    void manyQuadraticsGiveTheSameSetAsSolve() {
        for (int a = -100; a <= 100; a++) {
            for (int c = -100; c <= 100; c++) {
                if (a == 0) {
                    continue;
                }
                final PolynomialInequality inequality =
                        new PolynomialInequality(InequalityType.LESS_THAN_OR_EQUAL_TO, polynomial(a, 3, c), polynomial(0));
                assertEquals(inequality.solve(), inequality.solveWithSteps().result());
            }
        }
    }

    @Test
    void aHighDegreePolynomialHasOneTestPerInterval() {
        final double[] coefficients = new double[302];
        coefficients[0] = 1;
        coefficients[301] = -1;
        // x^301 - 1 > 0 has the single real root 1
        final Solution<RealSet> solution = steps(InequalityType.GREATER_THAN, polynomial(coefficients), polynomial(0));
        assertEquals(List.of("inequality.roots", "inequality.testDropped", "inequality.testKept",
                        "inequality.rootsDropped", "inequality.interval"),
                solution.steps().stream().map(Step::rule).toList());
        assertEquals("x \\in (1, \\infty)", solution.steps().get(4).latex());
    }

    @Test
    void theTestsNameTheInequalitysOwnVariable() {
        // t^2 - 4 < 0
        final PolynomialFunction left = new PolynomialFunction(
                List.of(new PolynomialTerm(1, "t", 2), new PolynomialTerm(-4, "t", 0)), "p", "t");
        final PolynomialFunction zero = new PolynomialFunction(List.of(new PolynomialTerm(0, "t", 0)), "z", "t");
        final List<Step> steps = steps(InequalityType.LESS_THAN, left, zero).steps();
        assertEquals("Test t = 0 in (-2, 2): the polynomial is -4 there, which satisfies the inequality, "
                + "so this interval is part of the solution.", Explanations.of(steps.get(2)));
    }

    @Test
    void everyTestOfAHighDegreePolynomialNamesItsVariable() {
        // t^400 - 1 > 0 has the roots -1 and 1, so three intervals are tested
        final PolynomialFunction left = new PolynomialFunction(
                List.of(new PolynomialTerm(1, "t", 400), new PolynomialTerm(-1, "t", 0)), "p", "t");
        final PolynomialFunction zero = new PolynomialFunction(List.of(new PolynomialTerm(0, "t", 0)), "z", "t");
        final List<String> tests = steps(InequalityType.GREATER_THAN, left, zero).steps().stream()
                .filter(step -> step.rule().startsWith("inequality.test"))
                .map(Explanations::of)
                .toList();
        assertEquals(3, tests.size());
        for (final String test : tests) {
            assertTrue(test.startsWith("Test t = "), test);
        }
    }

}
