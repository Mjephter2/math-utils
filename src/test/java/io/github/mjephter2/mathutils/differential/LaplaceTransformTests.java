package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LaplaceTransformTests {

    private static double value(final String text, final String variable, final double at) {
        final MultivariateFunction function = Functions.parse(text);
        return function.evaluate(Map.of(new Variable(variable), at));
    }

    @Nested
    class Transforms {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "0                   | 0",
            "1                   | 1/s",
            "7/2                 | 7/(2*s)",
            "t                   | 1/s^2",
            "3t^2                | 6/s^3",
            "-t^4                | -(24/s^5)",
            "e^(2t)              | 1/(s - 2)",
            "exp(-t/2)           | 1/(s + 1/2)",
            "t*e^(-3t)           | 1/(s + 3)^2",
            "cos(3t)             | s/(s^2 + 9)",
            "sin(3t)             | 3/(s^2 + 9)",
            "2cos(t) - 5sin(t)   | (2*s - 5)/(s^2 + 1)",
            "e^(-t)*cos(2t)      | (s + 1)/((s + 1)^2 + 4)",
            "e^(-t)*sin(2t)      | 2/((s + 1)^2 + 4)",
            "t*sin(2t)           | 4*s/(s^2 + 4)^2",
            "t*cos(2t)           | (s^2 - 4)/(s^2 + 4)^2",
            "sin(t)^2            | -(s/(2*(s^2 + 4))) + 1/(2*s)",
            "(t + 1)^2           | 2/s^3 + 2/s^2 + 1/s",
            "e^(sqrt(2)*t)       | 1/(s - sqrt(2))",
            "sin(sqrt(3)*t)      | sqrt(3)/(s^2 + 3)",
            "sqrt(2)*e^(sqrt(3)t)| sqrt(2)/(s - sqrt(3))",
            "(1 + sqrt(5))*e^(2t)| (1 + sqrt(5))/(s - 2)",
            "(1 - sqrt(5))/2     | -((-1 + sqrt(5))/(2*s))",
            "(1 + sqrt(5))*cos(t)| (1 + sqrt(5))*s/(s^2 + 1)",
            "(sqrt(5) + 1)*sin(t) - cos(t) | -((s - 1 - sqrt(5))/(s^2 + 1))",
            "e^((3 - sqrt(5))t/2)| 1/(s - 3/2 + sqrt(5)/2)",
            "e^t - e^(-t)        | 1/(s - 1) - 1/(s + 1)"})
        void ofATable(final String function, final String transform) {
            assertEquals(transform, ExpressionPrinter.print(LaplaceTransform.of(function)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"t^3*e^(-t)*sin(2t)", "(t + sin(t))^2", "e^(-t/2)*(cos(3t) - t)/7", "t^2*cos(t)*cos(2t)",
            "sin(t)^3", "(1 - e^(-t))^3", "t^5/3 - 0.25*t", "sqrt(5)*t*e^(-sqrt(5)*t)", "(2 - sqrt(3))/5*t*e^(-t)",
            "(1 + sqrt(2))*cos(t) - (3 - sqrt(2))*sin(t)", "sin(t)*cos(4t)*e^t"})
        void equalTheIntegralTheyStandFor(final String function) {
            final String transform = ExpressionPrinter.print(LaplaceTransform.of(function));
            final MultivariateFunction parsed = Functions.parse(function);
            final Variable t = new Variable("t");
            for (final double s : new double[] {2.5, 3, 4.2}) {
                // Simpson's rule up to where e^(-st) leaves nothing to add
                final int count = 40_000;
                final double width = 40.0 / count;
                double sum = 0;
                for (int i = 0; i <= count; i++) {
                    final double weight = i == 0 || i == count ? 1 : i % 2 == 1 ? 4 : 2;
                    sum += weight * parsed.evaluate(Map.of(t, i * width)) * Math.exp(-s * i * width);
                }
                final double integral = sum * width / 3;
                assertEquals(integral, value(transform, "s", s), 1e-9 * Math.max(1, Math.abs(integral)), transform);
            }
        }

        @Test
        void useAnotherLetterForAFunctionOfS() {
            assertEquals("1/(p^2 + 1)", ExpressionPrinter.print(LaplaceTransform.of("sin(s)")));
            assertEquals("1/s^2", ExpressionPrinter.print(LaplaceTransform.of("x")));
        }

        @Test
        void ofLargePowersAreFoundQuickly() {
            final Expression transform = assertTimeoutPreemptively(Duration.ofSeconds(10),
                    () -> LaplaceTransform.of("t^18 + t^60*sin(t)"));
            assertTrue(ExpressionPrinter.print(transform).startsWith("6402373705728000/s^19 + "));
        }
    }

    @Nested
    class Steps {

        private List<String> steps(final String function) {
            return LaplaceTransform.ofWithSteps(function).steps().stream()
                    .map(step -> step.rule().replace("laplace.", "") + ": " + step.latex()).toList();
        }

        @Test
        void lookUpASingleTerm() {
            assertEquals(List.of("shiftedPower: \\mathcal{L}\\left\\{t \\cdot e^{2t}\\right\\} = "
                    + "\\frac{1}{\\left(s - 2\\right)^{2}}"), steps("t*e^(2t)"));
        }

        @Test
        void multiplyOutLookUpAndAdd() {
            assertEquals(List.of("expand: \\sin\\left(t\\right)^{2} = -\\frac{\\cos\\left(2t\\right)}{2} + \\frac{1}{2}",
                    "cos: \\mathcal{L}\\left\\{-\\frac{\\cos\\left(2t\\right)}{2}\\right\\} = "
                            + "-\\frac{s}{2 \\cdot \\left(s^{2} + 4\\right)}",
                    "constant: \\mathcal{L}\\left\\{\\frac{1}{2}\\right\\} = \\frac{1}{2s}",
                    "add: \\mathcal{L}\\left\\{\\sin\\left(t\\right)^{2}\\right\\} = "
                            + "-\\frac{s}{2 \\cdot \\left(s^{2} + 4\\right)} + \\frac{1}{2s}"), steps("sin(t)^2"));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
            "0               | zero",
            "4               | constant",
            "t^2             | power",
            "e^t             | exponential",
            "t*e^t           | shiftedPower",
            "cos(t)          | cos",
            "sin(t)          | sin",
            "e^t*cos(t)      | cosShifted",
            "e^t*sin(t)      | sinShifted",
            "t*e^t*sin(t)    | timesPower",
            "cos(t) + sin(t) | cos,sin,add"})
        void useTheRuleForEachKindOfTerm(final String function, final String rules) {
            assertEquals(rules, String.join(",", LaplaceTransform.ofWithSteps(function).steps().stream()
                    .map(step -> step.rule().replace("laplace.", "")).toList()));
        }

        @Test
        void areExplainedWithTheLettersOfTheFunction() {
            final Solution<Expression> solution = LaplaceTransform.ofWithSteps("x*e^x");
            assertEquals("The transform of x^n is n!/s^(n+1), and a factor e^(ax) puts s - a in place of s.",
                    Explanations.of(solution.steps().get(0)));
            assertEquals(LaplaceTransform.of("x*e^x"), solution.result());
        }
    }

    @Nested
    class Problems {

        @ParameterizedTest
        @ValueSource(strings = {"ln(t)", "1/t", "sqrt(t)", "e^(t^2)", "pi*t", "sin(t + 1)", "tan(t)", "2^t",
            "e^(sqrt(2)*t)*e^(sqrt(3)*t)", "sqrt(2)*sin(sqrt(3)*t)"})
        void otherFunctionsAreRefused(final String function) {
            final UnsupportedOperationException problem = assertThrows(UnsupportedOperationException.class,
                    () -> LaplaceTransform.of(function));
            assertTrue(problem.getMessage().endsWith(": " + function), problem.getMessage());
        }

        @Test
        void aSecondVariableIsPointedOut() {
            final ParseException problem = assertThrows(ParseException.class, () -> LaplaceTransform.of("e^(-a*t)"));
            assertEquals("Expected one variable, but found a and t at index 6 in \"e^(-a*t)\"", problem.getMessage());
            assertFalse(assertThrows(ParseException.class, () -> LaplaceTransform.of("t +")).getMessage().isEmpty());
        }

        @Test
        void noTextIsRefused() {
            assertThrows(NullPointerException.class, () -> LaplaceTransform.of(null));
            assertThrows(NullPointerException.class, () -> LaplaceTransform.ofWithSteps(null));
        }
    }
}
