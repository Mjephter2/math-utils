package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The one solution of an equation that has given starting values. */
class StartingValuesTests {

    private static DifferentialSolution solve(final String equation, final String conditions) {
        return DifferentialEquation.parse(equation).solve(InitialConditions.parse(conditions));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // starting at 0
        "y' = 2y               | y(0) = 3                  | y = 3*e^(2*x)",
        "y' = y                | y(0) = 0                  | y = 0",
        "2y' + y = 0           | y(0) = -1/2               | y = -(e^(-(x/2))/2)",
        "y'' + y = 0           | y(0) = 1, y'(0) = 2       | y = cos(x) + 2*sin(x)",
        "y'' + 2y' + 5y = 0    | y(0) = 1, y'(0) = 0       | y = e^(-x)*cos(2*x) + e^(-x)*sin(2*x)/2",
        "y'' - 2y' + y = 0     | y(0) = 0, y'(0) = -2      | y = -2*x*e^x",
        "y'' - y' - y = 0      | y(0) = 0, y'(0) = 5       | y = sqrt(5)*e^((1 + sqrt(5))*x/2) - sqrt(5)*e^((1 - sqrt(5))*x/2)",
        "y''' = 6              | y(0) = 0, y'(0) = 0, y''(0) = 2 | y = x^2 + x^3",
        "y'''' + 2y'' + y = 0  | y(0) = 1, y'(0) = 0, y''(0) = 0, y'''(0) = 0 | y = cos(x) + x*sin(x)/2",
        "y'' + y = sin(x)      | y(0) = 0, y'(0) = 0       | y = sin(x)/2 - x*cos(x)/2",
        "y' = y - 1            | y(0) = 1                  | y = 1",
        // starting elsewhere, where the answer is written in powers of x - x0
        "y' = 2y               | y(1) = 3                  | y = 3*e^(2*(x - 1))",
        "x'' = 0               | x(-1/2) = 2, x'(-1/2) = 3 | x = 2 + 3*(t + 1/2)",
        "y' = x                | y(1) = 0                  | y = -(1/2) + x^2/2",
        "y' + y = e^x          | y(1) = 0                  | y = -(e*e^(-(x - 1))/2) + e^x/2",
        "y' + y = e^x + x      | y(1) = 2                  | y = (2 - e/2)*e^(-(x - 1)) + e^x/2 + x - 1",
        "y' = 5e^x             | y(2) = 1                  | y = 1 - 5*e^2 + 5*e^x",
        // roots with no exact form, or with two different square roots
        "y'''' - 5y'' + 6y = 0 | y(0) = 1, y'(0) = 0, y''(0) = 0, y'''(0) = 0 | y = -e^(sqrt(3)*x)"
                + " + 3*e^(sqrt(2)*x)/2 + 3*e^(-sqrt(2)*x)/2 - e^(-sqrt(3)*x)",
        "y''' + y' + y = 0     | y(0) = 0, y'(0) = 0, y''(0) = 0 | y = 0"})
    void givesTheOneSolution(final String equation, final String conditions, final String solution) {
        final DifferentialSolution solved = solve(equation, conditions);
        assertEquals(solution, solved.toString());
        assertEquals(List.of(), solved.constants());
    }

    /** Works out the values and derivatives of 200 random solutions at the point where they start. */
    @Test
    void theSolutionHasTheStartingValues() {
        final Random random = new Random(3);
        for (int run = 0; run < 200; run++) {
            final int order = 1 + run % 4;
            final int[] coefficients = random.ints(order + 1, -3, 4).toArray();
            coefficients[order] = 1;
            final int point = run % 2 == 0 ? 0 : random.nextInt(-2, 3);
            final String rightSide = random.nextInt(-3, 4) + "*x*sin(2x) + e^(" + random.nextInt(1, 3) + "x) + 1";
            final StringBuilder text = new StringBuilder("0");
            final StringBuilder conditions = new StringBuilder();
            final int[] values = random.ints(order, -4, 5).toArray();
            for (int i = 0; i <= order; i++) {
                text.append(" + (").append(coefficients[i]).append(")*y").append("'".repeat(i));
                if (i < order) {
                    conditions.append(i == 0 ? "" : ", ").append('y').append("'".repeat(i)).append('(').append(point)
                            .append(") = ").append(values[i]);
                }
            }
            final DifferentialSolution solution = solve(text + " = " + rightSide, conditions.toString());
            final String shown = text + " = " + rightSide + ", " + conditions + " has solution " + solution;
            MultivariateFunction derivative = solution.function();
            for (int i = 0; i < order; i++) {
                assertEquals(values[i], derivative.evaluate(Map.of(new Variable("x"), (double) point)), 1e-7, shown);
                derivative = derivative.partialDerivative(new Variable("x"));
            }
            assertEquals(0, Residual.of(coefficients, rightSide, solution, random), 1e-8, shown);
        }
    }

    /** The characteristic equation (r³ + r + 1)² = 0 has three roots with no exact form, each twice. */
    @Test
    void worksInDecimalsWithRepeatedRoots() {
        final DifferentialSolution solution = solve("y'''''' + 2y'''' + 2y''' + y'' + 2y' + y = 0",
                "y(0) = 1, y'(0) = 2, y''(0) = 3, y'''(0) = 4, y''''(0) = 5, y'''''(0) = 6");
        MultivariateFunction derivative = solution.function();
        for (int i = 0; i < 6; i++) {
            assertEquals(i + 1, derivative.evaluate(Map.of(new Variable("x"), 0.0)), 1e-6);
            derivative = derivative.partialDerivative(new Variable("x"));
        }
        assertEquals(0, Residual.of(new int[] {1, 2, 1, 2, 2, 0, 1}, "0", solution, new Random(1)), 1e-7);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = y   | x(0) = 1            | The equation is for y, but the starting values are for x",
        "y' = y   | y(0) = 1, y'(0) = 1 | An equation of order 1 needs 1 starting value, not 2",
        "y'' = y  | y(0) = 1            | An equation of order 2 needs 2 starting values, not 1"})
    void refusesConditionsThatDoNotFit(final String equation, final String conditions, final String message) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, () -> solve(equation, conditions)).getMessage());
    }

    @Test
    void refusesAnEquationItCannotSolve() {
        assertThrows(UnsupportedOperationException.class, () -> solve("y' = x + y^2", "y(0) = 1"));
    }
}
