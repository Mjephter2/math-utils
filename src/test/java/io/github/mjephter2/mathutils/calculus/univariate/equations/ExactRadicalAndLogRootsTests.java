package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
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
 * Tests that square-root and logarithm equations give their roots exactly, and their steps too.
 */
class ExactRadicalAndLogRootsTests {

    private static List<Step> sqrtSteps(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        return SquareRootEquation.builder().leftSide((SquareRootFunction) equation.getLeftSide())
                .rightSide(equation.getRightSide()).build().solveWithSteps().steps();
    }

    private static List<Step> logSteps(final String text) {
        final GeneralEquation equation = Functions.parseEquation(text);
        return LogEquation.builder().leftSide((LogFunction) equation.getLeftSide())
                .rightSide(equation.getRightSide()).build().solveWithSteps().steps();
    }

    /** The values of a check step, in the order given. */
    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sqrt(x) = x - 1; {(3 + √5)/2}",
            "sqrt(x + 2) = x; {2}",
            "sqrt(2x) = 1; {1/2}",
            "sqrt(x) = 1/3; {1/9}",
            "sqrt(x) = sqrt(1 - x); {1/2}",
            "sqrt(3x) = sqrt(1); {1/3}",
            "sqrt(x^2 + 1) = 2; {-√3, √3}",
            "sqrt(x) = -1; ∅",
            "ln(x^2) = ln(2); {-√2, √2}",
            "ln(3x) = ln(1); {1/3}",
            "ln(x) = 0; {1}",
            "ln(3x - 1) = ln(x); {1/2}",
            "ln(x^2 - 1) = ln(1); {-√2, √2}"})
    void answersAreExact(final String equation, final String expected) {
        assertEquals(expected, Functions.parseEquation(equation).solve().toString());
    }

    @Test
    void aRootThatIsOnlyApproximatelyKnownStaysADecimal() {
        // e^π has an exponent that is no fraction, so it is worked out as a double
        final EquationSolution solution = Functions.parseEquation("ln(x) = pi").solve();
        assertEquals("{23.140692632779263}", solution.toString());
        assertTrue(solution.exactValues().isEmpty());
        assertEquals(List.of(
                Step.of("logEquation.undoLog", "x = e^{3.141592653589793} = 23.140692632779263",
                        values("base", "e", "exponent", "3.141592653589793", "power", "23.140692632779263")),
                Step.of("logEquation.solveBodies", "x \\in \\{23.140692632779263\\}"),
                Step.of("logEquation.checkKept", "x \\approx 23.1407: \\quad \\ln\\left(23.1407\\right) \\approx 3.1416",
                        values("variable", "x", "candidate", "about 23.1407", "check", "ln(23.1407) ≈ 3.1416")),
                Step.of("logEquation.solutions", "x \\in \\{23.140692632779263\\}")),
                logSteps("ln(x) = pi").stream().map(step -> new Step(step.rule(), step.latex(), step.values(), List.of()))
                        .toList());
    }

    @Test
    void theSquareRootCandidatesAreExactAndCheckedWithRoundedValues() {
        final List<Step> steps = sqrtSteps("sqrt(x) = x - 1");
        assertEquals("x \\in \\{\\frac{3 - \\sqrt{5}}{2}, \\frac{3 + \\sqrt{5}}{2}\\}", steps.get(1).latex());
        assertEquals(Step.of("sqrtEquation.checkRejected", "x = \\frac{3 - \\sqrt{5}}{2} \\approx 0.382: \\quad \\sqrt{0.382}"
                        + " \\approx 0.618 \\ne -0.618",
                values("variable", "x", "candidate", "(3 - √5)/2 ≈ 0.382", "left", "about 0.618", "right", "about -0.618")),
                steps.get(2));
        assertEquals(Step.of("sqrtEquation.checkKept", "x = \\frac{3 + \\sqrt{5}}{2} \\approx 2.618: \\quad \\sqrt{2.618}"
                        + " \\approx 1.618 = 1.618",
                values("variable", "x", "candidate", "(3 + √5)/2 ≈ 2.618", "left", "about 1.618", "right", "about 1.618")),
                steps.get(3));
        assertEquals(Step.of("sqrtEquation.solutions", "x \\in \\{\\frac{3 + \\sqrt{5}}{2}\\}"), steps.get(4));
    }

    @Test
    void aFractionCandidateIsCheckedWithRoundedValues() {
        assertEquals(Step.of("sqrtEquation.checkKept",
                "x = \\frac{1}{9} \\approx 0.1111: \\quad \\sqrt{0.1111} \\approx 0.3333 = 0.3333",
                values("variable", "x", "candidate", "1/9 ≈ 0.1111", "left", "about 0.3333", "right", "about 0.3333")), sqrtSteps("sqrt(x) = 1/3").get(2));
    }

    @Test
    void twoSquareRootsAreComparedAtAnExactCandidate() {
        assertEquals(Step.of("sqrtEquation.checkKept", "x = \\frac{1}{2}: \\quad \\sqrt{0.5} = \\sqrt{0.5}",
                values("variable", "x", "candidate", "1/2", "left", "√0.5", "right", "√0.5")),
                sqrtSteps("sqrt(x) = sqrt(1 - x)").get(2));
        assertEquals(Step.of("sqrtEquation.checkKept", "x = 1: \\quad \\sqrt{3} = \\sqrt{3}",
                values("variable", "x", "candidate", "1", "left", "√3", "right", "√3")),
                sqrtSteps("sqrt(2x + 1) = sqrt(x + 2)").get(2));
    }

    @Test
    void twoSquareRootsOfALongDecimalAreComparedWithRoundedValues() {
        assertEquals(Step.of("sqrtEquation.checkKept", "x = \\frac{1}{3} \\approx 0.3333: \\quad \\sqrt{0.3333} = \\sqrt{0.3333}",
                values("variable", "x", "candidate", "1/3 ≈ 0.3333", "left", "about √0.3333", "right", "about √0.3333")),
                sqrtSteps("sqrt(x) = sqrt(1 - 2x)").get(2));
    }

    @Test
    void aCandidateUnderANegativeSquareRootIsUndefinedExactly() {
        // x - 5 = 2x - 3 gives x = -2, where x - 5 is -7
        final List<Step> steps = sqrtSteps("sqrt(x - 5) = sqrt(2x - 3)");
        assertEquals(Step.of("sqrtEquation.checkUndefined", "x = -2: \\quad -7 < 0",
                values("variable", "x", "candidate", "-2", "body", "-7")), steps.get(2));
        assertEquals("∅", Functions.parseEquation("sqrt(x - 5) = sqrt(2x - 3)").solve().toString());
    }

    @Test
    void aSquareRootEquationOfHigherDegreeHasExactCandidates() {
        // x³ = x² has the exact roots 0 (twice) and 1
        final GeneralEquation equation = Functions.parseEquation("sqrt(x^3) = x");
        assertEquals("{0 (×2), 1}", equation.solve().toString());
        final List<Step> steps = sqrtSteps("sqrt(x^3) = x");
        assertEquals(Step.of("sqrtEquation.checkKept", "x = 1: \\quad \\sqrt{1} = 1 = 1",
                values("variable", "x", "candidate", "1", "left", "1", "right", "1")), steps.get(3));
    }

    @Test
    void decimalCandidatesAreCheckedWithRoundedValues() {
        // x³ + x = 1 has one root, which has no exact form
        final EquationSolution solution = Functions.parseEquation("sqrt(x^3 + x) = 1").solve();
        assertEquals(1, solution.roots().size());
        assertEquals(0.6823278038280193, solution.roots().keySet().iterator().next(), 1e-12);
        assertEquals(Map.of(), solution.exactValues());
        assertEquals(Step.of("sqrtEquation.checkKept", "x \\approx 0.6823: \\quad \\sqrt{1} = 1 = 1",
                values("variable", "x", "candidate", "about 0.6823", "left", "1", "right", "1")),
                sqrtSteps("sqrt(x^3 + x) = 1").get(2));
        assertEquals("sqrtEquation.checkRejected", sqrtSteps("sqrt(x^3 + x) = -1").get(2).rule());
        assertEquals("sqrtEquation.checkKept", sqrtSteps("sqrt(x^3) = sqrt(1 - x)").get(2).rule());
        // πx³ + 1 = πx + 1 has the decimal candidates -1, 0 and 1, and πx + 1 is negative at -1
        assertEquals(List.of("sqrtEquation.squareBothRoots", "sqrtEquation.solveSquared", "sqrtEquation.checkUndefined",
                        "sqrtEquation.checkKept", "sqrtEquation.checkKept", "sqrtEquation.solutions"),
                sqrtSteps("sqrt(pi x^3 + 1) = sqrt(pi x + 1)").stream().map(Step::rule).toList());
    }

    @Test
    void aRejectedCandidateOfHigherDegreeIsCheckedExactly() {
        // x³ = x² gives 0 and 1, and at 1 the right side -x is -1
        assertEquals("{0 (×2)}", Functions.parseEquation("sqrt(x^3) = -x").solve().toString());
        assertEquals(Step.of("sqrtEquation.checkRejected", "x = 1: \\quad \\sqrt{1} = 1 \\ne -1",
                values("variable", "x", "candidate", "1", "left", "1", "right", "-1")), sqrtSteps("sqrt(x^3) = -x").get(3));
    }

    @Test
    void twoSquareRootsOfHigherDegreeAreComparedExactly() {
        // x³ = x gives -1, 0 and 1, and x³ is negative at -1
        assertEquals("{0, 1}", Functions.parseEquation("sqrt(x^3) = sqrt(x)").solve().toString());
        final List<Step> steps = sqrtSteps("sqrt(x^3) = sqrt(x)");
        assertEquals(Step.of("sqrtEquation.checkUndefined", "x = -1: \\quad -1 < 0",
                values("variable", "x", "candidate", "-1", "body", "-1")), steps.get(2));
        assertEquals(Step.of("sqrtEquation.checkKept", "x = 1: \\quad \\sqrt{1} = \\sqrt{1}",
                values("variable", "x", "candidate", "1", "left", "√1", "right", "√1")), steps.get(4));
    }

    @Test
    void theLogarithmCandidatesAreExactAndCheckedWithRoundedValues() {
        final List<Step> steps = logSteps("ln(x^2 - 1) = ln(1)");
        assertEquals("x \\in \\{-\\sqrt{2}, \\sqrt{2}\\}", steps.get(1).latex());
        assertEquals(Step.of("logEquation.checkKept", "x = -\\sqrt{2} \\approx -1.4142: \\quad \\ln\\left(1\\right) = 0",
                values("variable", "x", "candidate", "-√2 ≈ -1.4142", "check", "ln(1) = 0")), steps.get(2));
        assertEquals(Step.of("logEquation.solutions", "x \\in \\{-\\sqrt{2}, \\sqrt{2}\\}"), steps.get(4));
    }

    @Test
    void aLogarithmCandidateOutsideTheDomainIsDroppedExactly() {
        // 3x - 1 = x - 2 gives x = -1/2, where 3x - 1 is -5/2
        assertEquals("∅", Functions.parseEquation("ln(3x - 1) = ln(x - 2)").solve().toString());
        assertEquals(Step.of("logEquation.checkUndefined", "x = -\\frac{1}{2}: \\quad -2.5 \\le 0",
                values("variable", "x", "candidate", "-1/2", "body", "-2.5")), logSteps("ln(3x - 1) = ln(x - 2)").get(2));
    }

    @Test
    void theExactRootsMatchTheDoubles() {
        final EquationSolution solution = Functions.parseEquation("ln(x^2) = ln(2)").solve();
        final ExactNumber root2 = ExactNumber.of(2L).sqrt().orElseThrow();
        assertEquals(Map.of(-Math.sqrt(2), root2.negate(), Math.sqrt(2), root2), solution.exactRoots());
        assertEquals(Map.of(-Math.sqrt(2), 1, Math.sqrt(2), 1), solution.roots());
    }

    @Test
    void manySquareRootEquationsAreExactAndQuick() {
        for (int k = 2; k <= 1_000; k++) {
            // √(x² + 1) = k has the roots ±√(k² - 1)
            final EquationSolution solution = Functions.parseEquation("sqrt(x^2 + 1) = " + k).solve();
            assertEquals(ExactNumber.of((long) k * k - 1).sqrt().orElseThrow(),
                    solution.exactRoots().get(Math.sqrt((double) k * k - 1)));
        }
    }
}
