package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Solutions worked out step by step as decimals. */
class NumericSolutionTests {

    private static NumericSolution follow(final String equation, final String conditions, final double end) {
        return DifferentialEquation.parse(equation).solveNumerically(InitialConditions.parse(conditions), end);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = y                | y(0) = 1             | 5",
        "y' = y                | y(0) = 1             | -5",
        "y' = x*y              | y(1) = -2            | 3",
        "y' = y(1 - y/10)      | y(0) = 1             | 20",
        "y' = x/y              | y(0) = -2            | -4",
        "y' = 2x*y^2           | y(0) = 1/2           | 1",
        "x*y' + 2y = x^2       | y(1) = 0             | 6",
        "y' = 1 + y^2          | y(0) = 0             | 3/2",
        "y'' = -y              | y(0) = 0, y'(0) = 1  | 30",
        "y'' + 2y' + 5y = x    | y(0) = 1, y'(0) = 0  | 4",
        "2y''' - y' = e^x      | y(0) = 1, y'(0) = 0, y''(0) = 3 | 2",
        "y' = 0                | y(0) = 1/3           | 7",
        "y' = x^5              | y(0) = 0             | 1000000",
    })
    void theValuesAreThoseOfTheExactSolution(final String equation, final String conditions, final String end) {
        final double last = Functions.parse(end).evaluate(Map.of());
        final NumericSolution solution = follow(equation, conditions, last);
        final MultivariateFunction exact = Functions.parse(ExpressionPrinter.print(DifferentialEquation.parse(equation)
                .solve(InitialConditions.parse(conditions)).formula().right()));
        assertTrue(solution.isComplete());
        assertEquals(last, solution.end());
        for (int i = 0; i <= 200; i++) {
            final double x = solution.start() + (last - solution.start()) * i / 200;
            final double y = exact.evaluate(Map.of(new Variable("x"), x));
            assertEquals(y, solution.valueAt(x), 1e-8 * (1 + Math.abs(y)), "at " + x);
        }
    }

    @Test
    void equationsWithoutAFormula() {
        // from mpmath's odefun with 20 digits
        assertEquals(0.557161754119232, follow("y' = x + y^2", "y(0) = 0", 1).valueAt(1), 1e-9);
        assertEquals(-0.998949814623851, follow("y'' = -sin(y)", "y(0) = 1, y'(0) = 0", 10).valueAt(10), 1e-8);
        assertEquals(2.07239097676259, follow("e^x*y' + sin(x*y) = 2^x", "y(0) = 1", 2).valueAt(2), 1e-9);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // the solution runs off to infinity
        "y' = y^2       | y(0) = 1   | 3  | 1",
        "y' = y^2       | y(0) = -1  | -3 | -1",
        // the first zero of a combination of Airy functions
        "y' = x + y^2   | y(0) = 0   | 3  | 1.986352707430",
        "y' = 1 + y^2   | y(0) = 0   | 9  | 1.570796326795",
        // the equation is not defined further on
        "y' = 1/x       | y(-1) = 0  | 1  | 0",
        "y' = 1/x^2     | y(-1) = 0  | 1  | 0",
        "y' = ln(x)     | y(1) = 0   | -1 | 0",
        // the slope becomes infinite
        "y' = -1/y      | y(0) = 1   | 3  | 0.5",
    })
    void aSolutionThatEndsEarly(final String equation, final String conditions, final double asked, final double end) {
        final NumericSolution solution = follow(equation, conditions, asked);
        assertFalse(solution.isComplete());
        assertEquals(end, solution.end(), 1e-7);
        assertTrue(Double.isFinite(solution.valueAt(solution.end())));
        assertThrows(IllegalArgumentException.class, () -> solution.valueAt(asked));
    }

    @Test
    void aSolutionThatNeedsTooManyShortSteps() {
        final NumericSolution solution = follow("y' = sin(10^7*x)*10^7", "y(0) = 0", 1000);
        assertFalse(solution.isComplete());
        assertTrue(solution.end() > 0 && solution.end() < 1000);
        assertEquals(1 - Math.cos(1e7 * solution.end()), solution.valueAt(solution.end()), 1e-4);
    }

    @Test
    void valuesOutsideTheSolution() {
        final NumericSolution solution = follow("y' = y", "y(1) = 1", 2);
        assertEquals(1, solution.start());
        assertEquals("The solution is known from 1.0 to 2.0, not at 0.5",
                assertThrows(IllegalArgumentException.class, () -> solution.valueAt(0.5)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> solution.valueAt(2.5));
        assertThrows(IllegalArgumentException.class, () -> solution.valueAt(Double.NaN));
        final NumericSolution back = follow("y' = y", "y(1) = 1", 0);
        assertEquals(Math.exp(-0.5), back.valueAt(0.5), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> back.valueAt(-0.1));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = x + y^2            | 2 | 3 | 11",
        "y*y' = x                | 2 | 4 | 0.5",
        "x*y' + y = y'           | 3 | 4 | -2",
        "2y' = 0                 | 1 | 1 | 0",
        "y' = 1/x                | 0 | 1 | Infinity",
        "y' = ln(y)              | 0 | -1 | NaN",
        "dP/dt = P(1 - P/10)     | 0 | 5 | 2.5",
    })
    void theSlopeThroughAPoint(final String equation, final double x, final double y, final double expected) {
        assertEquals(expected, DifferentialEquation.parse(equation).highestDerivative(x, y), 1e-14);
    }

    @Test
    void theHighestDerivativeFromTheLowerOnes() {
        final DifferentialEquation equation = DifferentialEquation.parse("2y''' + y''*y' = x*y");
        assertEquals((5.0 * 7 - 3 * 2) / 2, equation.highestDerivative(5, 7, 2, 3));
        assertEquals("An equation of order 3 needs 3 values, not 2",
                assertThrows(IllegalArgumentException.class, () -> equation.highestDerivative(1, 2, 3)).getMessage());
        final DifferentialEquation first = DifferentialEquation.parse("y' = y");
        assertEquals("An equation of order 1 needs 1 value, not 0",
                assertThrows(IllegalArgumentException.class, () -> first.highestDerivative(1)).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"y'^2 = y", "sin(y') = x", "y' - y' = y^2"})
    void equationsThatCannotBeSolvedForTheHighestDerivative(final String text) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals("This differential equation cannot be solved for its highest derivative: " + text,
                assertThrows(UnsupportedOperationException.class, () -> equation.highestDerivative(1, 1)).getMessage());
        final InitialConditions conditions = InitialConditions.parse("y(0) = 1");
        assertThrows(UnsupportedOperationException.class, () -> equation.solveNumerically(conditions, 1));
    }

    @Test
    void anEquationWithAPartThatHasNoValue() {
        assertEquals("A part of this equation has no value: y' = y + 1/0",
                assertThrows(UnsupportedOperationException.class, () -> follow("y' = y + 1/0", "y(0) = 1", 1)).getMessage());
    }

    @Test
    void startsAndEndsThatDoNotFit() {
        assertEquals("The equation has no value for the highest derivative at the starting values",
                assertThrows(ArithmeticException.class, () -> follow("x*y' = y", "y(0) = 1", 1)).getMessage());
        assertEquals("The end has to be a finite number other than the starting point 1.0, not 1.0",
                assertThrows(IllegalArgumentException.class, () -> follow("y' = y", "y(1) = 1", 1)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> follow("y' = y", "y(1) = 1", Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> follow("y' = y", "z(1) = 1", 2));
        assertThrows(IllegalArgumentException.class, () -> follow("y'' = y", "y(1) = 1", 2));
    }
}
