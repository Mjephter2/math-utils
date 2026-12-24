package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InverseLaplaceTransformTests {

    private static String inverse(final String transform) {
        return ExpressionPrinter.print(LaplaceTransform.inverse(transform));
    }

    /** Checks that the transform of the inverse has the values of the given transform. */
    private static void assertLeadsBack(final String transform) {
        final String back = ExpressionPrinter.print(LaplaceTransform.of(inverse(transform)));
        for (final double at : new double[] {9.5, 13}) {
            final Map<Variable, Double> point = Map.of(new Variable("s"), at);
            final double expected = Functions.parse(transform).evaluate(point);
            assertEquals(expected, Functions.parse(back).evaluate(point), 1e-6 * Math.abs(expected) + 1e-12,
                    transform + " led to " + back);
        }
    }

    @Nested
    class Results {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "0                        | 0",
            "3/s                      | 3",
            "5/s^3                    | 5*t^2/2",
            "1/(2s + 1)               | e^(-(t/2))/2",
            "2/(s - 3)^2              | 2*t*e^(3*t)",
            "1/(s^2 + 3s + 2)         | e^(-t) - e^(-2*t)",
            "(s + 1)/(s^2 - 1)        | e^t",
            "s/(s^2 + 9)              | cos(3*t)",
            "(s + 3)/(s^2 + 2s + 5)   | e^(-t)*cos(2*t) + e^(-t)*sin(2*t)",
            "(s^2 - 1)/(s^2 + 1)^2    | t*cos(t)",
            "1/(s^2 + 1)^2            | -(t*cos(t)/2) + sin(t)/2",
            "1/((s + 1)*(s + 2)^2)    | e^(-t) - t*e^(-2*t) - e^(-2*t)",
            "1/(s - sqrt(2))          | e^(sqrt(2)*t)",
            "1/s - 1/(s + 1)          | 1 - e^(-t)",
            "-(s + 1)^(-2)            | -t*e^(-t)",
            "1/(s^2 + 2*sqrt(3)*s + 9)| sqrt(6)*e^(-sqrt(3)*t)*sin(sqrt(6)*t)/6",
            "sqrt(4)/s*2^(-1)         | 1"})
        void ofATable(final String transform, final String function) {
            assertEquals(function, inverse(transform));
        }

        @ParameterizedTest
        @ValueSource(strings = {"1/(s^2 - 2)", "s/((s^4 + 1)*(s^2 - 3))", "1/((s^2 - 2)*(s^2 - 3)*(s^4 + 1))",
            "1/(s^4 + 1)", "1/((s^2 + 2)*(s^2 + 3))", "1/((s^2 - 2)*(s^2 - 3))",
            "(s^3 - 2s)/((s^2 - 2)^2*(s^2 - 3)*(s^2 + 2)*(s - 1))", "1/((s^2 - 2s - 1)^2*(s^2 - 3))",
            "s^7/(s^2 + 2s + 2)^4", "1/(s^4*(s + 1)^4)", "(s - 1/3)/(s^2 + s/2 + 5)^3"})
        void haveTheGivenTransform(final String transform) {
            assertLeadsBack(transform);
        }

        @Test
        void ofRandomFractionsHaveTheGivenTransform() {
            final Random random = new Random(7);
            for (int i = 0; i < 200; i++) {
                final StringBuilder bottom = new StringBuilder("1");
                int degree = 0;
                for (int j = random.nextInt(3); j >= 0; j--) {
                    final int power = 1 + random.nextInt(2);
                    final boolean isSquare = random.nextBoolean();
                    bottom.append("*(").append(isSquare ? "s^2 + (" + (random.nextInt(9) - 4) + ")*s" : "2*s")
                            .append(" + (").append(random.nextInt(13) - 6).append("))^").append(power);
                    degree += isSquare ? 2 * power : power;
                }
                assertLeadsBack("(" + (1 + random.nextInt(5)) + "*s^" + random.nextInt(degree) + " + "
                        + random.nextInt(7) + ")/(" + bottom + ")");
            }
        }

        @Test
        void areWrittenInAnotherLetterThanTheTransform() {
            assertEquals("t", inverse("1/p^2"));
            assertEquals("x", inverse("1/t^2"));
        }

        @Test
        void ofLargeDegreesAreFoundQuickly() {
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
                assertTrue(inverse("1/(s + 1)^40").startsWith("t^39*e^(-t)/"));
                assertTrue(inverse("1/(s^2 + 1)^20").contains("t^19*"));
            });
        }
    }

    @Nested
    class Steps {

        private List<String> steps(final String transform) {
            return LaplaceTransform.inverseWithSteps(transform).steps().stream()
                    .map(step -> step.rule().replace("laplace.", "") + ": " + step.latex()).toList();
        }

        private String rules(final String transform) {
            return String.join(",", LaplaceTransform.inverseWithSteps(transform).steps().stream()
                    .map(step -> step.rule().replace("laplace.", "")).toList());
        }

        @Test
        void splitTheFractionAndLookUpEachPart() {
            assertEquals(List.of(
                    "factor: \\frac{1}{s^{2} + 3s + 2} = \\frac{1}{\\left(s + 1\\right) \\cdot \\left(s + 2\\right)}",
                    "guess: \\frac{1}{\\left(s + 1\\right) \\cdot \\left(s + 2\\right)} = "
                            + "\\frac{A}{s + 1} + \\frac{B}{s + 2}",
                    "compare: 1 = A \\cdot \\left(s + 2\\right) + B \\cdot \\left(s + 1\\right)",
                    "unknowns: A = 1, \\quad B = -1",
                    "split: \\frac{1}{s^{2} + 3s + 2} = \\frac{1}{s + 1} - \\frac{1}{s + 2}",
                    "inverseShiftedPower: \\mathcal{L}^{-1}\\left\\{\\frac{1}{s + 1}\\right\\} = e^{-t}",
                    "inverseShiftedPower: \\mathcal{L}^{-1}\\left\\{-\\frac{1}{s + 2}\\right\\} = -e^{-2t}",
                    "inverseAdd: \\mathcal{L}^{-1}\\left\\{\\frac{1}{s^{2} + 3s + 2}\\right\\} = e^{-t} - e^{-2t}"),
                    steps("1/(s^2 + 3s + 2)"));
        }

        @Test
        void useTwoLettersAboveAQuadraticFactorAndAFractionForEachPower() {
            final List<String> steps = steps("(s^2 - 1)/(s^2 + 1)^2");
            assertEquals("guess: \\frac{s^{2} - 1}{\\left(s^{2} + 1\\right)^{2}} = "
                    + "\\frac{As + B}{\\left(s^{2} + 1\\right)^{2}} + \\frac{Cs + D}{s^{2} + 1}", steps.get(0));
            assertEquals("compare: s^{2} - 1 = As + B + \\left(Cs + D\\right) \\cdot \\left(s^{2} + 1\\right)",
                    steps.get(1));
            assertEquals("unknowns: A = 0, \\quad B = -2, \\quad C = 0, \\quad D = 1", steps.get(2));
        }

        @Test
        void giveZeroToTheLettersOfPartsThatAreNotThere() {
            assertEquals("unknowns: A = 2, \\quad B = 0, \\quad C = 1", steps("(s^2 + 2)/s^3").get(2));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "0                        | inverseZero",
            "3/s^2                    | inversePower",
            "1/(s + 1)^40             | inverseShiftedPower",
            "1/(2s + 1)               | rewrite,inverseShiftedPower",
            "1/(2s + 1)^2             | rewrite,inverseShiftedPower",
            "2/(s^2 + 4)              | inverseWave",
            "1/((s + 1)^2 + 4)        | inverseShiftedWave",
            "1/(s^2 + 1)^2            | inverseRepeatedWave",
            "1/s^2 + 1/s              | inversePower,inversePower,inverseAdd",
            "1/((s^2 - 2)*(s^2 - 3))  | guess,compare,unknowns,split,inverseRealPair,inverseRealPair,inverseAdd",
            "1/(s^6*(s + 1))          | splitLong,inversePower,inversePower,inversePower,inversePower,inversePower,"
                    + "inversePower,inverseShiftedPower,inverseAdd"})
        void useTheRulesThatFit(final String transform, final String rules) {
            assertEquals(rules, rules(transform));
        }

        @Test
        void areExplainedWithTheLettersOfTheTransform() {
            final Solution<Expression> solution = LaplaceTransform.inverseWithSteps("1/(A^2 + A)");
            assertEquals("Multiply by the factors of the denominator. Both sides must be equal for every A, so each power "
                    + "of A has the same coefficient on both sides.", Explanations.of(solution.steps().get(2)));
            assertEquals("B = 1, \\quad C = -1", solution.steps().get(3).latex());
            assertEquals(LaplaceTransform.inverse("1/(A^2 + A)"), solution.result());
        }
    }

    @Nested
    class Problems {

        @ParameterizedTest
        @ValueSource(strings = {"e^(-s)/s", "sin(s)/s", "sin(1)/s", "sqrt(s)/s", "s^(1/2)/s^2", "2^s/s^3", "1/(s - s)", "0^(-1)", "pi/s",
            "sqrt(-2)/s", "sqrt(2 + sqrt(3))/s", "1/s^41", "s^(1/s)", "1/(s^30*(s^20 + 1))",
            "1/((s + sqrt(2))*(s + sqrt(3)))"})
        void otherExpressionsAreRefused(final String transform) {
            assertEquals("Only fractions of polynomials up to degree 40, such as 1/(s^2 + 1), can be turned back into a "
                    + "function here, with fractions or a square root as numbers: " + transform,
                    assertThrows(UnsupportedOperationException.class, () -> LaplaceTransform.inverse(transform))
                            .getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1", "s", "s/(s + 1)", "(s^2 + 1)/(s^2 - 1)"})
        void aDegreeAboveTheLineThatIsTooHighIsRefused(final String transform) {
            assertEquals("This is not the transform of a function: the degree above the line has to be below the degree "
                    + "under it: " + transform, assertThrows(UnsupportedOperationException.class,
                    () -> LaplaceTransform.inverse(transform)).getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"1/(s^3 + s + 1)", "1/(s^4 + 2)", "1/(s^4 - 2s^2 - 1)", "1/((s - sqrt(2))*(s^2 - 3))", "1/(s*(s - 1)*(s - sqrt(2)))",
            "1/((s^2 + 6)*(s + sqrt(2) - 1/2))",
            "s/(s^2 + 2*sqrt(3)*s + 9)^2", "1/(s^4 + s^3 + s^2 + s + 1)", "1/(s^2 + sqrt(2))", "1/(s^2 + sqrt(2)*s - 5)"})
        void denominatorsWithoutSimpleFactorsAreRefused(final String transform) {
            assertEquals("No factors of the denominator with fractions or square roots as numbers were found: " + transform,
                    assertThrows(UnsupportedOperationException.class, () -> LaplaceTransform.inverse(transform))
                            .getMessage());
        }

        @Test
        void aSecondVariableIsPointedOut() {
            assertEquals("Expected one variable, but found s and a at index 7 in \"1/(s + a)\"",
                    assertThrows(ParseException.class, () -> LaplaceTransform.inverse("1/(s + a)")).getMessage());
        }

        @Test
        void noTextIsRefused() {
            assertThrows(NullPointerException.class, () -> LaplaceTransform.inverse(null));
            assertThrows(NullPointerException.class, () -> LaplaceTransform.inverseWithSteps(null));
        }
    }
}
