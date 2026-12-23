package io.github.mjephter2.mathutils.differential;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Linear differential equations with constant coefficients and a right side. */
class RightSideTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // numbers and powers of x
        "y' + y = 1                  | y = C*e^(-x) + 1",
        "y' = x^2 - 3                | y = C + x^3/3 - 3*x",
        "y'' - 2y' - y = 1           | y = C_1*e^((1 + sqrt(2))*x) + C_2*e^((1 - sqrt(2))*x) - 1",
        "y''' - y' = x               | y = C_1*e^x + C_2 + C_3*e^(-x) - x^2/2",
        "y' - (1 + sqrt(2))y = x/3   | y = C*e^((1 + sqrt(2))*x) + (1 - sqrt(2))*x/3 + (-3 + 2*sqrt(2))/3",
        "y' + y = 1 + sqrt(2)        | y = C*e^(-x) + 1 + sqrt(2)",
        "y' = 2*sqrt(3)              | y = C + 2*sqrt(3)*x",
        // exponentials, also when they solve the equation without its right side
        "y' + y = exp(-x/2)          | y = C*e^(-x) + 2*e^(-(x/2))",
        "y'' - 2y' + y = e^x         | y = (C_1 + C_2*x)*e^x + x^2*e^x/2",
        "y'' - y = 1/e^x             | y = C_1*e^x + C_2*e^(-x) - x*e^(-x)/2",
        "y' - 2y = 3(e^x)^2          | y = C*e^(2*x) + 3*x*e^(2*x)",
        // sines and cosines
        "y'' + y = sin(x)            | y = C_1*cos(x) + C_2*sin(x) - x*cos(x)/2",
        "y'' - y = cos(-3x)          | y = C_1*e^x + C_2*e^(-x) - cos(3*x)/10",
        "y' + y = 2cos(x)            | y = C*e^(-x) + cos(x) + sin(x)",
        // sums and products
        "y'' + y = x*e^x             | y = C_1*cos(x) + C_2*sin(x) + x*e^x/2 - e^x/2",
        "y'' + 4y = cos(x)^2         | y = C_1*cos(2*x) + C_2*sin(2*x) + x*sin(2*x)/8 + 1/8",
        "y'' + 2y' + 5y = e^(-x)*cos(2x) | y = e^(-x)*(C_1*cos(2*x) + C_2*sin(2*x)) + x*e^(-x)*sin(2*x)/4",
        "y'' + 2y' + 2y = x*e^(-x)*sin(x) | y = e^(-x)*(C_1*cos(x) + C_2*sin(x)) - x^2*e^(-x)*cos(x)/4"
                + " + x*e^(-x)*sin(x)/4",
        // terms on the same side as the function, and terms that cancel
        "y' + x = 0                  | y = C - x^2/2",
        "y' + y + sin(x)^2 = 1 - cos(x)^2 | y = C*e^(-x)",
        "x' = t                      | x = C + t^2/2"})
    void addsOneSolutionOfTheFullEquation(final String text, final String solution) {
        assertEquals(solution, DifferentialEquation.parse(text).solve().toString());
    }

    /** Puts the solutions of 300 random equations of order 1 to 4 back into their equations. */
    @Test
    void everySolutionSatisfiesItsEquation() {
        final Random random = new Random(416);
        final String[] waves = {"1", "sin(x)", "cos(2x)", "cos(x)*sin(2x)"};
        for (int run = 0; run < 300; run++) {
            final int order = 1 + run % 4;
            final int[] coefficients = random.ints(order + 1, -3, 4).toArray();
            coefficients[order] = 1 + random.nextInt(2);
            final String rightSide = "(" + random.nextInt(-5, 6) + ")*x^" + random.nextInt(4) + "*e^(("
                    + random.nextInt(-2, 3) + ")*x)*" + waves[random.nextInt(4)] + " + x/3 - 2";
            final StringBuilder text = new StringBuilder("0");
            for (int i = 0; i <= order; i++) {
                text.append(" + (").append(coefficients[i]).append(")*y").append("'".repeat(i));
            }
            text.append(" = ").append(rightSide);
            final DifferentialSolution solution = DifferentialEquation.parse(text.toString()).solve();
            assertEquals(0, Residual.of(coefficients, rightSide, solution, random), 1e-9,
                    text + " has solution " + solution);
        }
    }

    /** y' + y = x^90 has the solution x^90 - 90x^89 + 90·89x^88 - …, with coefficients up to 90!. */
    @Test
    void handlesHighPowers() {
        final String solution = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> DifferentialEquation.parse("y' + y = x^90").solve().toString());
        assertTrue(solution.startsWith("y = C*e^(-x) + x^90 - 90*x^89 + 8010*x^88 - "), solution);
    }

    @ParameterizedTest
    @ValueSource(strings = {"y'' + y = tan(x)", "y'' + y = ln(x)", "y'' + y = 1/x", "y'' + y = pi", "y'' + y = e^(x + 1)",
        "y'' + y = sin(1)", "y'' + y = sin(x^2)", "y'' + y = cos(1)", "y'' + y = cos(x + 1)", "y'' + y = sqrt(x)",
        "y'' + y = sqrt(-1)", "y'' + y = x^x", "y'' + y = x^(1/2)", "y'' + y = x^101", "y'' + y = 2^x", "y'' + y = 1/0",
        "y'' + y = 1/(x + 1)", "y'' + y = 1/cos(x)", "y'' + y = x^-1", "y'' + y = e", "y'' + y = tan(x) + 1",
        "y'' + y = (cos(x) + e^x + x)^60", "y'' + y = sqrt(2) + sqrt(3)", "y'' - sqrt(2)y = sqrt(3)", "y'' = sin(tan(x))",
        "y'' = -tan(x)", "y'' = 2/tan(x)"})
    void refusesOtherRightSides(final String text) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals("The terms without y can only be sums and products of powers of x, e^(kx), sin(kx) and cos(kx), "
                + "with fractions or a square root as numbers: " + text,
                assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"y' = sin(0) + x | y = C + x^2/2", "y' = cos(0) | y = C + x",
        "y' = e^0 + exp(x - x) | y = C + 2*x", "y' = sqrt(4) | y = C + 2*x", "y' = (e^(-1*x))^-2 | y = C + e^(2*x)/2"})
    void worksOutConstants(final String text, final String solution) {
        assertEquals(solution, DifferentialEquation.parse(text).solve().toString());
    }
}
