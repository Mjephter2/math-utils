package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Solutions of systems worked out step by step as decimals. */
class NumericSystemTests {

    private static Map<String, NumericSolution> follow(final String system, final String conditions, final double end) {
        return DifferentialSystem.parse(system).solveNumerically(SystemConditions.parse(conditions), end);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "x' = x + 2y, y' = 3x + 2y          | x(0) = 1, y(0) = 0            | 3",
        "x' = -y, y' = x                    | y(1) = 2, x(1) = 1            | -20",
        "x' = y + 1, y' = x - sin(t)        | x(0) = 0, y(0) = 1            | 4",
        "x' + y' = 4x + t, x' - y' = 2x     | x(0) = 1, y(0) = 1            | 2",
        "x' = 2x + y, y' = 2y + z, z' = 2z  | x(0) = 1, y(0) = -1, z(0) = 1 | 2"})
    void theValuesAreThoseOfTheExactSolution(final String system, final String conditions, final double end) {
        final Map<String, NumericSolution> solutions = follow(system, conditions, end);
        final List<MultivariateFunction> exact = DifferentialSystem.parse(system).solve(SystemConditions.parse(conditions))
                .functions();
        final List<NumericSolution> found = List.copyOf(solutions.values());
        for (int i = 0; i < found.size(); i++) {
            assertTrue(found.get(i).isComplete());
            final double start = found.get(i).start();
            for (int k = 0; k <= 50; k++) {
                final double t = start + (end - start) * k / 50;
                final double value = exact.get(i).evaluate(Map.of(new Variable("t"), t));
                assertEquals(value, found.get(i).valueAt(t), 1e-7 * (1 + Math.abs(value)), "at " + t);
            }
        }
    }

    @Test
    void preyAndPredatorsKeepTheirConstant() {
        final Map<String, NumericSolution> solutions = follow("x' = x - x*y, y' = x*y - y", "x(0) = 2, y(0) = 1", 30);
        assertEquals(List.of("x", "y"), List.copyOf(solutions.keySet()));
        for (int t = 0; t <= 30; t++) {
            final double x = solutions.get("x").valueAt(t);
            final double y = solutions.get("y").valueAt(t);
            // x - ln(x) + y - ln(y) never changes
            assertEquals(3 - Math.log(2), x - Math.log(x) + y - Math.log(y), 1e-8, "at " + t);
        }
        assertThrows(UnsupportedOperationException.class, () -> solutions.remove("x"));
    }

    @Test
    void aPendulumKeepsItsEnergy() {
        final Map<String, NumericSolution> solutions = follow("a' = v, v' = -sin(a)", "a(0) = 3, v(0) = 0", 40);
        for (int t = 0; t <= 40; t++) {
            final double speed = solutions.get("v").valueAt(t);
            assertEquals(-Math.cos(3), speed * speed / 2 - Math.cos(solutions.get("a").valueAt(t)), 1e-8, "at " + t);
        }
    }

    @Test
    void allFunctionsEndWhereOneRunsOffToInfinity() {
        final Map<String, NumericSolution> solutions = follow("x' = x^2, y' = 1", "x(0) = 1, y(0) = 0", 3);
        for (final NumericSolution solution : solutions.values()) {
            assertFalse(solution.isComplete());
            assertEquals(1, solution.end(), 1e-7);
        }
        assertEquals(0.5, solutions.get("y").valueAt(0.5), 1e-9);
    }

    @Test
    void theDerivativesAtAPoint() {
        assertArrayEquals(new double[] {-4, 3}, DifferentialSystem.parse("x' = x - x*y, y' = x*y - y").derivatives(0, 2, 3));
        assertArrayEquals(new double[] {5, 1}, DifferentialSystem.parse("x' + y' = t*x, x' - y' = 4").derivatives(3, 2, 0));
        assertArrayEquals(new double[] {Double.POSITIVE_INFINITY, 1},
                DifferentialSystem.parse("x' = 1/t, y' = x").derivatives(0, 1, 1));
        final DifferentialSystem system = DifferentialSystem.parse("x' = y, y' = x");
        assertEquals("The system needs a value for each of x, y, not 1 of them",
                assertThrows(IllegalArgumentException.class, () -> system.derivatives(0, 1)).getMessage());
    }

    @Test
    void manyFunctionsTogether() {
        // a ring of ten numbers, where each moves towards the next, keeps their sum
        final Map<String, NumericSolution> solutions = follow("a' = b-a, b' = c-b, c' = d-c, d' = f-d, f' = g-f, g' = h-g, "
                + "h' = k-h, k' = m-k, m' = n-m, n' = a-n", "a(0) = 10, b(0) = 0, c(0) = 0, d(0) = 0, f(0) = 0, g(0) = 0, "
                + "h(0) = 0, k(0) = 0, m(0) = 0, n(0) = 0", 200);
        solutions.values().forEach(solution -> assertEquals(1, solution.valueAt(200), 1e-7));
        assertEquals(10, solutions.values().stream().mapToDouble(solution -> solution.valueAt(3)).sum(), 1e-8);
    }

    @Test
    void systemsThatCannotBeFollowed() {
        assertEquals("This system cannot be solved for its derivatives: x'^2 = y, y' = x",
                assertThrows(UnsupportedOperationException.class, () -> follow("x'^2 = y, y' = x", "x(0) = 1, y(0) = 1", 1))
                        .getMessage());
        assertEquals("A part of this system has no value: x' = y + 1/0, y' = x",
                assertThrows(UnsupportedOperationException.class,
                        () -> follow("x' = y + 1/0, y' = x", "x(0) = 1, y(0) = 1", 1)).getMessage());
        for (final String system : List.of("x' = 1/t, y' = x", "x' + y' = x, x' + y' = 2y")) {
            assertEquals("The system has no value for a derivative at the starting values",
                    assertThrows(ArithmeticException.class, () -> follow(system, "x(0) = 1, y(0) = 1", 1)).getMessage());
        }
    }

    @Test
    void startsAndEndsThatDoNotFit() {
        assertEquals("The end has to be a finite number other than the starting point 1.0, not 1.0",
                assertThrows(IllegalArgumentException.class, () -> follow("x' = x", "x(1) = 1", 1)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> follow("x' = x", "x(1) = 1", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> follow("x' = x", "y(1) = 1", 2));
        assertThrows(NullPointerException.class, () -> DifferentialSystem.parse("x' = x").solveNumerically(null, 1));
    }
}
