package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Linear differential equations with constant coefficients and nothing on the right side. */
class ConstantCoefficientTests {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // first order
        "y' = 2y                         | y = C*e^(2*x)",
        "y' = y                          | y = C*e^x",
        "3y' + y = 0                     | y = C*e^(-(x/3))",
        "y' = 0                          | y = C",
        "sqrt(2)y' = y                   | y = C*e^(sqrt(2)*x/2)",
        // two real roots
        "y'' + 3y' + 2y = 0              | y = C_1*e^(-x) + C_2*e^(-2*x)",
        "y'' = y'                        | y = C_1*e^x + C_2",
        "y'' - 2y = 0                    | y = C_1*e^(sqrt(2)*x) + C_2*e^(-sqrt(2)*x)",
        "y'' - y' - y = 0                | y = C_1*e^((1 + sqrt(5))*x/2) + C_2*e^((1 - sqrt(5))*x/2)",
        "y'' - 2y' - y = 0               | y = C_1*e^((1 + sqrt(2))*x) + C_2*e^((1 - sqrt(2))*x)",
        "-y'' + 4y = 0                   | y = C_1*e^(2*x) + C_2*e^(-2*x)",
        // one real root twice
        "y'' + 2y' + y = 0               | y = (C_1 + C_2*x)*e^(-x)",
        "y'' = 0                         | y = C_1 + C_2*x",
        // a pair of complex roots
        "y'' + y = 0                     | y = C_1*cos(x) + C_2*sin(x)",
        "-y'' - 9y = 0                   | y = C_1*cos(3*x) + C_2*sin(3*x)",
        "y'' + 2y' + 5y = 0              | y = e^(-x)*(C_1*cos(2*x) + C_2*sin(2*x))",
        "y'' + y' + y = 0                | y = e^(-(x/2))*(C_1*cos(sqrt(3)*x/2) + C_2*sin(sqrt(3)*x/2))",
        "y'' + sqrt(2)y' + y = 0         | y = e^(-(sqrt(2)*x/2))*(C_1*cos(sqrt(2)*x/2) + C_2*sin(sqrt(2)*x/2))",
        // higher orders
        "y''' - 3y'' + 3y' - y = 0       | y = (C_1 + C_2*x + C_3*x^2)*e^x",
        "y'''' = 0                       | y = C_1 + C_2*x + C_3*x^2 + C_4*x^3",
        "y'''' + 2y'' + y = 0            | y = (C_1 + C_2*x)*cos(x) + (C_3 + C_4*x)*sin(x)",
        "y'''' - y = 0                   | y = C_1*e^x + C_2*e^(-x) + C_3*cos(x) + C_4*sin(x)",
        "y'''' + 5y'' + 4y = 0           | y = C_1*cos(x) + C_2*sin(x) + C_3*cos(2*x) + C_4*sin(2*x)",
        "y''' - 2y = 0                   | y = C_1*e^(2^(1/3)*x) + e^(-(2^(1/3)/2)*x)*(C_2*cos(sqrt(3)*2^(1/3)/2*x)"
                + " + C_3*sin(sqrt(3)*2^(1/3)/2*x))",
        // other names, also when one of them is C
        "x'' + 4x = 0                    | x = C_1*cos(2*t) + C_2*sin(2*t)",
        "dC/dK = C                       | C = A*e^K",
        // coefficients that have to be worked out
        "y' = (3 - 1)^2 y/2^-1 - 3*2*y   | y = C*e^(2*x)",
        "2(y'' + y) = -(y - y')*0 + y'*0 | y = C_1*cos(x) + C_2*sin(x)"})
    void givesTheGeneralSolution(final String text, final String solution) {
        assertEquals(solution, DifferentialEquation.parse(text).solve().toString());
    }

    @Test
    void writesLatex() {
        assertEquals("y = C_{1} \\cdot e^{\\sqrt{2} \\cdot x} + C_{2} \\cdot e^{-\\sqrt{2} \\cdot x}",
                DifferentialEquation.parse("y'' = 2y").solve().toLatex());
    }

    @Test
    void namesTheConstants() {
        assertEquals(List.of(new Variable("C")), DifferentialEquation.parse("y' = y").solve().constants());
        final DifferentialSolution solution = DifferentialEquation.parse("y'' = y").solve();
        assertEquals(List.of(new Variable("C_1"), new Variable("C_2")), solution.constants());
        assertEquals("y", ExpressionPrinter.print(solution.formula().left()));
    }

    /** Roots with no exact form give decimals: √2·y' = √3·y grows as e^(√(3/2)·x). */
    @Test
    void usesDecimalsForRootsWithNoExactForm() {
        assertEquals(Math.exp(Math.sqrt(1.5)), value("sqrt(2)y' = sqrt(3)y", 1, 1), 1e-12);
        final double root = Math.sqrt(2 * Math.sqrt(3));
        assertEquals(Math.exp(root) + Math.exp(-root), value("y'' = 2sqrt(3)y", 1, 1, 1), 1e-11);
    }

    private static double value(final String text, final double x, final double... constants) {
        final DifferentialSolution solution = DifferentialEquation.parse(text).solve();
        return solution.function().evaluate(values(solution, x, constants));
    }

    private static Map<Variable, Double> values(final DifferentialSolution solution, final double x,
                                                final double... constants) {
        final Map<Variable, Double> values = new HashMap<>();
        values.put(new Variable("x"), x);
        for (int i = 0; i < constants.length; i++) {
            values.put(solution.constants().get(i), constants[i]);
        }
        return values;
    }

    /** Puts the solutions of 300 random equations of order 1 to 5 back into their equations. */
    @Test
    void everySolutionSatisfiesItsEquation() {
        final Random random = new Random(20261223);
        for (int run = 0; run < 300; run++) {
            final int order = 1 + run % 5;
            final int[] coefficients = random.ints(order + 1, -6, 7).toArray();
            coefficients[order] = 1 + random.nextInt(3);
            final StringBuilder text = new StringBuilder("0");
            for (int i = 0; i <= order; i++) {
                text.append(" + (").append(coefficients[i]).append(")*y").append("'".repeat(i));
            }
            text.append(" = 0");
            final DifferentialSolution solution = DifferentialEquation.parse(text.toString()).solve();
            assertEquals(order, solution.constants().size());
            final double x = random.nextDouble();
            final Map<Variable, Double> values = values(solution, x,
                    random.doubles(order, -2, 2).toArray());
            MultivariateFunction derivative = solution.function();
            double sum = 0;
            double size = 1;
            for (int i = 0; i <= order; i++) {
                final double part = coefficients[i] * derivative.evaluate(values);
                sum += part;
                size += Math.abs(part);
                derivative = i < order ? derivative.partialDerivative(new Variable("x")) : derivative;
            }
            assertEquals(0, sum / size, 1e-9, text + " has solution " + solution);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"y' = y^2", "y'^2 = y", "2^y = y'", "y' = 1/y", "sin(y') = y", "y*y' = 1", "y'/y + y^y = 0",
        "y'^x = 1", "x^2*y' = y*y"})
    void refusesAnEquationThatIsNotLinear(final String text) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals("Only linear differential equations can be solved, and this one is not linear: " + text,
                assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"x*y' = y", "y' = pi*y", "y'' + sin(x)y = 0", "y' = (sqrt(2) + sqrt(3))y",
        "y' = y/0", "y' = sqrt(-2)y", "y' = 2^(1/2)y", "y' = 1.5^200*y", "y' = cos(1)y", "y' = -(x)y", "y' = 2^x*y",
        "y' = sqrt(x)*y"})
    void refusesACoefficientThatIsNotAnExactConstant(final String text) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals("Only differential equations whose coefficients are fractions or square roots can be solved: "
                + text, assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }

    @Test
    void refusesATermWithoutTheFunction() {
        final DifferentialEquation equation = DifferentialEquation.parse("y'' + y = sin(x)");
        assertEquals("Only differential equations in which every term has y or a derivative of it can be solved: "
                + "y'' + y = sin(x)", assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }
}
