package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.ParseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Systems with terms that hold no function, and with starting values. */
class SystemConditionsTests {

    private static final Variable T = new Variable("t");

    private static DifferentialSystemSolution solve(final String system, final String conditions) {
        return DifferentialSystem.parse(system).solve(SystemConditions.parse(conditions));
    }

    /** Checks that a solution solves x' = right[0], y' = right[1] when its constants are 1.3 and -0.6. */
    private static void assertSolves(final String[] right, final DifferentialSystemSolution solution) {
        final Map<Variable, Double> point = new HashMap<>(Map.of(T, 0.7));
        solution.constants().forEach(constant -> point.put(constant, constant.getName().endsWith("1") ? 1.3 : -0.6));
        final List<MultivariateFunction> functions = solution.functions();
        final Map<Variable, Double> values = Map.of(T, 0.7, new Variable("x"), functions.get(0).evaluate(point),
                new Variable("y"), functions.get(1).evaluate(point));
        for (int i = 0; i < 2; i++) {
            final double expected = Functions.parse(right[i]).evaluate(values);
            assertEquals(expected, functions.get(i).partialDerivative(T).evaluate(point), 1e-7 * (1 + Math.abs(expected)),
                    () -> String.join(", ", right) + ": " + solution);
        }
    }

    @Nested
    class RightSides {

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x' = y + 1, y' = x - sin(t)   | x = C_1*e^t + C_2*e^(-t) + sin(t)/2, y = C_1*e^t - C_2*e^(-t) - 1 + cos(t)/2",
            "x' = -y + cos(t), y' = x      | x = C_1*cos(t) + C_2*sin(t) + t*cos(t)/2 + sin(t)/2, "
                    + "y = C_1*sin(t) - C_2*cos(t) + t*sin(t)/2",
            "x' = 2x + y + t*e^(2t), y' = 2y + e^(2t) | x = C_1*e^(2*t) + C_2*t*e^(2*t) + t^2*e^(2*t), "
                    + "y = C_2*e^(2*t) + t*e^(2*t)",
            "x' = t^2, y' = x              | x = C_2 + t^3/3, y = C_1 + C_2*t + t^4/12",
            "x' + y' = 2, x' - y' = 2t     | x = C_1 + t^2/2 + t, y = C_2 - t^2/2 + t"})
        void addOneSolution(final String system, final String solution) {
            assertEquals(solution, DifferentialSystem.parse(system).solve().toString());
        }

        @Test
        void ofRandomSystemsAreSolved() {
            final String[] sides = {"3", "t", "t^2 - 1", "e^t", "t*e^(-t)", "sin(t)", "cos(2t)", "e^(-t)*sin(t)", "0", "e^(2t) + t"};
            final Random random = new Random(3);
            for (int run = 0; run < 200; run++) {
                final String[] right = new String[2];
                for (int i = 0; i < 2; i++) {
                    right[i] = "(" + (random.nextInt(5) - 2) + ")*x + (" + (random.nextInt(5) - 2) + ")*y + "
                            + sides[random.nextInt(sides.length)];
                }
                final DifferentialSystem system = DifferentialSystem.parse("x' = " + right[0] + ", y' = " + right[1]);
                assertSolves(right, system.solve());
                // and with starting values at a point other than 0
                final DifferentialSystemSolution started = system.solve(SystemConditions.parse("y(1/2) = 2, x(1/2) = -1"));
                assertSolves(right, started);
                assertEquals(-1, started.functions().get(0).evaluate(Map.of(T, 0.5)), 1e-7, started::toString);
                assertEquals(2, started.functions().get(1).evaluate(Map.of(T, 0.5)), 1e-7, started::toString);
            }
        }

        @Test
        void ofAnotherKindAreRefused() {
            assertEquals("The terms without x, y can only be sums and products of powers of t, e^(kt), sin(kt) and cos(kt), "
                    + "with fractions or a square root as numbers: x' = y + tan(t), y' = x",
                    assertThrows(UnsupportedOperationException.class, () -> DifferentialSystem.parse(
                            "x' = y + tan(t), y' = x").solve()).getMessage());
        }
    }

    @Nested
    class StartingValues {

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x' = -y, y' = x                    | x(0) = 1, y(0) = 0    | x = cos(t), y = sin(t)",
            "x' = -y, y' = x                    | x(1) = 1, y(1) = 2    | x = cos(t - 1) - 2*sin(t - 1), "
                    + "y = sin(t - 1) + 2*cos(t - 1)",
            "x' = x + 2y, y' = 3x + 2y          | x(0) = 1, y(0) = -1   | x = e^(-t), y = -e^(-t)",
            "x' = x + 2y, y' = 3x + 2y          | x(0) = 0, y(0) = 0    | x = 0, y = 0",
            "x' = -x/10, y' = x/10 - y/20       | x(0) = 100, y(0) = 0  | x = 100*e^(-(t/10)), "
                    + "y = 200*e^(-(t/20)) - 200*e^(-(t/10))",
            "x' = y + 1, y' = x - sin(t)        | x(0) = 0, y(0) = 0    | x = e^t/4 - e^(-t)/4 + sin(t)/2, "
                    + "y = e^t/4 + e^(-t)/4 - 1 + cos(t)/2",
            "x' = y, y' = 0*x + 1               | x(2) = 0, y(2) = 0    | x = -2 - 2*(t - 2) + t^2/2, y = -2 + t",
            "x' = x + 1, y' = y                 | x(1) = 0, y(1) = 1    | x = e^(t - 1) - 1, y = e^(t - 1)"})
        void pickOneSolution(final String system, final String conditions, final String solution) {
            final DifferentialSystemSolution found = solve(system, conditions);
            assertEquals(solution, found.toString());
            assertEquals(List.of(), found.constants());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {"x(0) = 1 | x", "x(0) = 1, y(0) = 2, z(0) = 3 | x, y, z",
            "x(0) = 1, z(0) = 1 | x, z"})
        void haveToBeForTheFunctionsOfTheSystem(final String conditions, final String names) {
            assertEquals("The system needs starting values for x, y, not for " + names,
                    assertThrows(IllegalArgumentException.class, () -> solve("x' = y, y' = x", conditions)).getMessage());
        }
    }

    @Nested
    class Conditions {

        @Test
        void areReadInAnyOrder() {
            final SystemConditions conditions = SystemConditions.parse("y(1/2) = sqrt(3); x(0.5) = -2");
            assertEquals(ExactNumber.fraction(1, 2), conditions.point());
            assertEquals(ExactNumber.of(-2), conditions.values().get("x"));
            assertEquals("y(1/2) = sqrt(3), x(1/2) = -2", conditions.toString().replace("\u221a3", "sqrt(3)"));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x(0) = 1, y = 2       | Expected a starting value such as x(0) = 1            | 9",
            "x(0) = 1, y'(0) = 2   | Expected a starting value such as x(0) = 1            | 9",
            "x(0) = 1, y(1) = 2    | Expected every starting value to be at the same point | 9",
            "x(0) = 1, x(0) = 1    | The starting value of x is given twice                | 9",
            "x(0) = pi             | Expected a fraction or a square root                  | 6"})
        void pointOutWhatIsWrong(final String text, final String problem, final int index) {
            final ParseException e = assertThrows(ParseException.class, () -> SystemConditions.parse(text));
            assertEquals(problem + " at index " + index + " in \"" + text + "\"", e.getMessage());
        }

        @Test
        void needAPointAndValues() {
            final Map<String, ExactNumber> values = new LinkedHashMap<>();
            assertThrows(IllegalArgumentException.class, () -> new SystemConditions(ExactNumber.ONE, values));
            values.put("x", null);
            assertThrows(NullPointerException.class, () -> new SystemConditions(ExactNumber.ONE, values));
            assertThrows(NullPointerException.class, () -> new SystemConditions(null, Map.of("x", ExactNumber.ONE)));
            assertThrows(NullPointerException.class, () -> SystemConditions.parse(null));
            assertThrows(NullPointerException.class, () -> DifferentialSystem.parse("x' = x").solve(null));
        }
    }
}
