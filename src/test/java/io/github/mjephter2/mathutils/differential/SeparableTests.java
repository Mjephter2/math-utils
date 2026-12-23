package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionPrinter;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Equations y' = f(x)·g(y) that are not linear. */
class SeparableTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final Variable C = new Variable("C");

    private static DifferentialSolution solve(final String equation) {
        return DifferentialEquation.parse(equation).solve();
    }

    private static DifferentialSolution solve(final String equation, final String conditions) {
        return DifferentialEquation.parse(equation).solve(InitialConditions.parse(conditions));
    }

    private static List<String> written(final List<Step> steps) {
        return steps.stream().map(step -> step.rule().replace("differential.", "") + ": " + step.latex()).toList();
    }

    private static MultivariateFunction function(final Object text) {
        return Functions.parse(text + " + 0*x + 0*y + 0*C");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // powers of y
        "y' = y^2              | y = 1/(C - x) or y = 0",
        "y' = 2x*y^2           | y = 1/(C - x^2) or y = 0",
        "y' = x/y              | y = sqrt(x^2 + C) or y = -sqrt(x^2 + C)",
        "y*y' = sin(x)         | y = sqrt(C - 2*cos(x)) or y = -sqrt(C - 2*cos(x))",
        "y^2*y' = x^2          | y = (x^3 + C)^(1/3)",
        "y' = y^3              | y = 1/sqrt(C - 2*x) or y = -(1/sqrt(C - 2*x)) or y = 0",
        "y' = sqrt(y)          | y = (x/2 + C)^2 or y = 0",
        "y' = sqrt(y - 1)      | y = (x/2 + C)^2 + 1 or y = 1",
        "y' = (2y + 1)^2       | y = 1/(2*(C - 2*x)) - 1/2 or y = -(1/2)",
        "y' = (x^2 + 1)/(y + 1) | y = sqrt(2*x^3/3 + 2*x + C) - 1 or y = -sqrt(2*x^3/3 + 2*x + C) - 1",
        // logarithms of y
        "y' = y(1 - y/10)      | y = 10/(1 + C*e^(-x)) or y = 0",
        "y' = y^2 - 1          | y = (1 + C*e^(2*x))/(1 - C*e^(2*x)) or y = -1",
        "y' = (1 + y^2)/y      | y = sqrt(C*e^(2*x) - 1) or y = -sqrt(C*e^(2*x) - 1)",
        "y' = y - y^3          | y = 1/sqrt(1 + C*e^(-2*x)) or y = -(1/sqrt(1 + C*e^(-2*x))) or y = 0",
        "y' = y + y^3          | y = 1/sqrt(C*e^(-2*x) - 1) or y = -(1/sqrt(C*e^(-2*x) - 1)) or y = 0",
        "y' = (4 - y^2)/y      | y = sqrt(C*e^(-2*x) + 4) or y = -sqrt(C*e^(-2*x) + 4)",
        "x*y' = y^2 + y        | y = 1/(C/x - 1) or y = 0",
        // other functions of y
        "y*y' = y^2            | y = C*e^x",
        "y' = y^2 - y          | y = 1/(1 - C*e^x) or y = 0",
        "y' = 1 + y^2          | y = tan(x + C)",
        "y' = (y^2 + 4)*x      | y = 2*tan(x^2 + C)",
        "y' = e^(x - y)        | y = ln(e^x + C)",
        "y' = x*e^y            | y = -ln(C - x^2/2)",
        "dP/dt = 0.5P(1 - P/100) | P = 100/(1 + C*e^(-(t/2))) or P = 0",
    })
    void theGeneralSolution(final String equation, final String expected) {
        final DifferentialSolution solution = solve(equation);
        assertEquals(expected, solution.toString());
        assertFalse(solution.isImplicit());
        assertEquals(List.of(C), solution.constants());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = x*y/(1 + y^2)    | y^2/2 + ln(abs(y)) = x^2/2 + C or y = 0",
        "y' = y*ln(y)          | ln(abs(ln(y))) = x + C or y = 1",
        "y' = (y - 1)/(x*y)    | y + ln(abs(y - 1)) = ln(abs(x)) + C or y = 1",
        "y' = cos(x)*cos(y)^2  | sin(y)/cos(y) = sin(x) + C",
        "y' = (y^2 - 3y + 2)/y | -ln(abs(y - 1)) + 2*ln(abs(y - 2)) = x + C or y = 2 or y = 1",
        "y' = e^(-y)/(1 + y)   | y*e^y = x + C",
        "y' = e^(y^2)/y        | -(e^(-y^2)/2) = x + C",
        "y' = y/ln(y)          | ln(y)^2/2 = x + C",
        "y' = (1 + y^2)/arctan(y) | arctan(y)^2/2 = x + C",
        "y' = cot(y)           | -ln(abs(cos(y))) = x + C",
        "y' = y(y - 1)/(2y + 1) | 3*ln(abs(y - 1)) - ln(abs(y)) = x + C or y = 0 or y = 1",
        "y' = (y^4 + 1)*x/y^3  | ln(y^4 + 1)/4 = x^2/2 + C",
        "y' = (y^3 + 2)/y^2    | ln(abs(y^3 + 2))/3 = x + C",
        "y' = 1/(1 + y^4)      | y^5/5 + y = x + C",
    })
    void aSolutionThatStaysImplicit(final String equation, final String expected) {
        final DifferentialSolution solution = solve(equation);
        assertEquals(expected, solution.toString());
        assertTrue(solution.isImplicit());
        assertTrue(assertThrows(UnsupportedOperationException.class, solution::function).getMessage()
                .startsWith("The solution is not solved for the unknown function: "));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = y^2             | y(0) = 1    | y = 1/(1 - x)",
        "y' = x/y             | y(0) = -2   | y = -sqrt(x^2 + 4)",
        "y' = x/y             | y(0) = 2    | y = sqrt(x^2 + 4)",
        "y^2*y' = x^2         | y(0) = 2    | y = (x^3 + 8)^(1/3)",
        "y' = y(1 - y/10)     | y(0) = 1    | y = 10/(1 + 9*e^(-x))",
        "y' = (y^2 - 1)*x     | y(0) = 0    | y = (1 - e^x^2)/(1 + e^x^2)",
        "y' = (1 + y^2)/y     | y(0) = -1   | y = -sqrt(2*e^(2*x) - 1)",
        "y' = (y^2 - 1)/y     | y(0) = 1/2  | y = sqrt(-(3*e^(2*x)/4) + 1)",
        "y' = e^(x - y)       | y(0) = 0    | y = x",
        "y*y' = y^2           | y(0) = 3    | y = 3*e^x",
        "y' = y(1 - y)/(x + pi) | y(1) = 1/2 | y = 1/(1 + pi/(x + pi) + 1/(x + pi))",
        "y' = 1 + y^2         | y(0) = 1    | y = tan(x + pi/4)",
        "y' = 1 + y^2         | y(0) = -1   | y = tan(x - pi/4)",
        "y' = 1 + y^2         | y(0) = sqrt(3) | y = tan(x + pi/3)",
        "y' = 1 + y^2         | y(0) = 2    | y = tan(x + arctan(2))",
        "y' = x*y/(1 + y^2)   | y(0) = 1    | y^2/2 + ln(abs(y)) = x^2/2 + 1/2",
        // y keeps a value for which g is 0
        "y' = y^2             | y(0) = 0    | y = 0",
        "y' = y(1 - y/10)     | y(3) = 10   | y = 10",
        "y' = sin(y)*x        | y(3) = 0    | y = 0",
        // both signs of the root start at 0
        "y*y' = 1             | y(0) = 0    | y = sqrt(2)*sqrt(x) or y = -sqrt(2)*sqrt(x)",
        "y*y' = x             | y(0) = 0    | y = sqrt(x^2) or y = -sqrt(x^2)",
        "y' = (1 + y^2)/y     | y(0) = 0    | y = sqrt(e^(2*x) - 1) or y = -sqrt(e^(2*x) - 1)",
    })
    void theSolutionWithAStartingValue(final String equation, final String condition, final String expected) {
        final DifferentialSolution solution = solve(equation, condition);
        assertEquals(expected, solution.toString());
        assertEquals(List.of(), solution.constants());
        assertEquals(List.of(), solution.constantSolutions());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y^2                | 1/2", "x*y^2             | -3",     "x/y               | 2",
        "x/y                | -2",  "x^2/y^2           | 1",      "y^3               | 1/2",
        "y^3                | -1/2", "x*y^4            | 1/2",    "sqrt(y)           | 1",
        "x*y^(3/2)          | 1/4", "(3y + 2)^2        | -1/2",   "(x + 1)/(2y - 1)  | 3",
        "y*(1 - y)          | 1/4", "y*(1 - y)         | 3",      "y*(1 - y)         | -1/4",
        "2x*y*(5 - y)       | 1",   "(y - 1)*(y - 2)   | 0",      "(y^2 - 1)*x       | 1/3",
        "y^2 - 2            | 0",   "(2y + 1)*(y - 3)  | 1",      "(y^2 + y)/x       | 1",
        "(1 + y^2)/y        | -1",  "x*(4 - y^2)/y     | 1",      "(3 - 2y^2)/y      | 2",
        "1 + y^2            | 1/2", "(y^2 + 4)*x       | 2",      "(y^2 + 2y + 2)/x  | 0",
        "e^(x - y)          | 0",   "x*e^y             | -1",     "e^(2y)*cos(x)     | -1",
        "e^(1 - 3y)         | 1",   "x*y/(1 + y^2)     | 1",      "y*ln(y)           | 2",
        "y*(1 - y)/(x*ln(x)) | 1/2", "y*(y - 1)/(2y + 1) | 3", "y*(1 - y)/(x*(1 + x)) | 2",
        "y*ln(y)*x          | 1/2", "(y - 1)/(x*y)     | 3",      "cos(x)*cos(y)^2   | 1/2",
        "y - y^3            | 1/2", "sin(y)            | 1",      "x*y^2/(1 - y)     | 1/2",
        "sqrt(x)*y^2        | -1",  "ln(x)/y           | 1",      "y^2/(x^2 + 1)     | 1",
    })
    void theSolutionFulfillsTheEquationAndTheStartingValue(final String right, final String start) {
        final MultivariateFunction slope = function(right);
        final DifferentialSolution solution = solve("y' = " + right, "y(3/4) = " + start);
        final double first = function(start).evaluate(Map.of(X, 0.0, Y, 0.0, C, 0.0));
        assertEquals(1, solution.formulas().size());
        final Relation formula = solution.formula();
        if (solution.isImplicit()) {
            // G(y) = F(x) + C holds at the start, and G'(y)·y' = F'(x) at every point
            final MultivariateFunction difference = function(ExpressionPrinter.print(formula.left()) + " - ("
                    + ExpressionPrinter.print(formula.right()) + ")");
            assertEquals(0, difference.evaluate(Map.of(X, 0.75, Y, first, C, 0.0)), 1e-12);
            for (double x = 0.3; x < 2; x += 0.31) {
                final Map<Variable, Double> at = Map.of(X, x, Y, first, C, 0.0);
                assertEquals(0, difference.partialDerivative(X).evaluate(at)
                        + difference.partialDerivative(Y).evaluate(at) * slope.evaluate(at), 1e-9, solution.toString());
            }
            return;
        }
        final MultivariateFunction y = function(ExpressionPrinter.print(formula.right()));
        final MultivariateFunction derivative = y.partialDerivative(X);
        for (double x = 0.7; x < 0.8; x += 0.0125) {
            final Map<Variable, Double> at = new HashMap<>(Map.of(X, x, Y, 0.0, C, 0.0));
            final double value = y.evaluate(at);
            final double rate = derivative.evaluate(at);
            at.put(Y, value);
            assertEquals(slope.evaluate(at), rate, 1e-9 * (1 + Math.abs(rate)), solution.toString());
        }
        assertEquals(first, y.evaluate(Map.of(X, 0.75, Y, 0.0, C, 0.0)), 1e-12);
    }

    @Test
    void theStepsOfLogisticGrowth() {
        assertEquals(List.of(
                "separable: y' = x \\cdot \\left(y - \\frac{y^{2}}{10}\\right)",
                "separate: -\\frac{10}{y \\cdot \\left(y - 10\\right)} \\, dy = x \\, dx",
                "integrate: \\int -\\frac{10}{y \\cdot \\left(y - 10\\right)} \\, dy = \\int x \\, dx \\quad \\Rightarrow \\quad "
                        + "\\ln\\left(\\left|y\\right|\\right) - \\ln\\left(\\left|y - 10\\right|\\right) = \\frac{x^{2}}{2} + C",
                "solveSeparated: y = \\frac{10}{1 + C \\cdot e^{-\\frac{x^{2}}{2}}}",
                "constantSolutions: y = \\frac{10}{1 + C \\cdot e^{-\\frac{x^{2}}{2}}} \\text{ or } y = 0",
                "startingConstant: C = 9",
                "solution: y = \\frac{10}{1 + 9e^{-\\frac{x^{2}}{2}}}"),
                written(DifferentialEquation.parse("y' = x*y*(1 - y/10)").solveWithSteps(InitialConditions.parse("y(0) = 1"))
                        .steps()));
    }

    @Test
    void theStepsWithTwoSignsAndNoConstantSolution() {
        assertEquals(List.of(
                "separate: y \\, dy = x \\, dx",
                "integrate: \\int y \\, dy = \\int x \\, dx \\quad \\Rightarrow \\quad \\frac{y^{2}}{2} = \\frac{x^{2}}{2} + C",
                "solveSeparated: y = \\sqrt{x^{2} + C} \\text{ or } y = -\\sqrt{x^{2} + C}"),
                written(DifferentialEquation.parse("y' = x/y").solveWithSteps().steps()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y*y' = 1            | y' = \\frac{1}{y}",
        "y*y' = x + 1        | y' = \\left(x + 1\\right) \\cdot \\frac{1}{y}",
        "x*y' = y^2 + 1      | y' = \\frac{1}{x} \\cdot \\left(y^{2} + 1\\right)",
        "(y + 1)y' = x + 1   | y' = \\left(x + 1\\right) \\cdot \\frac{1}{y + 1}",
        "y' = x + x*y^2      | y' = x \\cdot \\left(1 + y^{2}\\right)",
    })
    void theEquationWrittenAsAProduct(final String equation, final String expected) {
        assertEquals("separable: " + expected, written(DifferentialEquation.parse(equation).solveWithSteps().steps())
                .get(0));
    }

    @Test
    void theStepsOfAnImplicitSolution() {
        assertEquals(List.of(
                "separable: y' = \\frac{x}{y^{4} + 1}",
                "separate: \\left(y^{4} + 1\\right) \\, dy = x \\, dx",
                "integrate: \\int \\left(y^{4} + 1\\right) \\, dy = \\int x \\, dx \\quad \\Rightarrow \\quad "
                        + "\\frac{y^{5}}{5} + y = \\frac{x^{2}}{2} + C",
                "startingConstant: C = \\frac{6}{5}",
                "solution: \\frac{y^{5}}{5} + y = \\frac{x^{2}}{2} + \\frac{6}{5}"),
                written(DifferentialEquation.parse("(1 + y^4)*y' = x").solveWithSteps(InitialConditions.parse("y(0) = 1"))
                        .steps()));
    }

    @Test
    void theStepWhenTheFunctionKeepsItsValue() {
        final List<Step> steps = DifferentialEquation.parse("y' = x*y^2").solveWithSteps(InitialConditions.parse("y(2) = 0"))
                .steps();
        assertEquals(List.of("staysConstant: y = 0"), written(steps));
        assertEquals("For y = 0, the right side is 0 and y does not change. So y keeps its starting value.",
                Explanations.of(steps.get(0)));
    }

    @Test
    void theWordsUseTheNamesInTheEquation() {
        final List<Step> steps = DifferentialEquation.parse("t*v' = v^2").solveWithSteps(InitialConditions.parse("v(1) = 1"))
                .steps();
        assertEquals("Write the equation as v' = a part with only t, times a part with only v.",
                Explanations.of(steps.get(0)));
        assertEquals("Write v' as dv/dt, and bring everything with v to the left side and everything with t to the right "
                + "side.", Explanations.of(steps.get(1)));
        assertEquals("Solve for v. Here C can stand for another number than before, since a constant that is changed is "
                + "still a constant.", Explanations.of(steps.get(3)));
        assertEquals("Dividing by v^2 left out where it is 0. A solution that has such a value keeps it, so there are "
                + "constant solutions too.", Explanations.of(steps.get(4)));
        assertEquals("Put the starting value into the solution and solve for C.", Explanations.of(steps.get(5)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' = x + y^2       | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y' = x + y^2",
        "y'^2 = y           | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y'^2 = y",
        "y' = sin(x*y)      | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y' = sin(x*y)",
        "y' = e^(x*y)       | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y' = e^(x*y)",
        "y'*sin(y') = y     | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y'*sin(y') = y",
        "y'*y = 0           | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y'*y = 0",
        "y' = x*y + x + y^2 | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y' = x*y + x + y^2",
        "(x + y)y' = y^2    | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): (x + y)y' = y^2",
        "y' - y' = y^2      | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y' - y' = y^2",
        "y'' = y^2          | This differential equation is not linear, and it cannot be written as y' = f(x)*g(y): y'' = y^2",
        "y' = sqrt(1 - y^2) | Solving this equation needs the integral of 1/sqrt(1 - y^2), for which no formula was found: y' = sqrt(1 - y^2)",
        "y' = e^(x^2)*y^2   | Solving this equation needs the integral of e^(x^2), for which no formula was found: y' = e^(x^2)*y^2",
        "y' = y^2/0         | A number in this equation or its solution has no exact form: y' = y^2/0",
    })
    void equationsWithNoSolutionThatIsFound(final String text, final String message) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals(message, assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }

    @Test
    void aStartingValueThatDoesNotGiveTheConstant() {
        final DifferentialEquation equation = DifferentialEquation.parse("x*y' = y^2");
        assertEquals("The starting value y(0) = 1 does not give the constant in y = 1/(C - ln(abs(x))) or y = 0",
                assertThrows(ArithmeticException.class, () -> equation.solve(InitialConditions.parse("y(0) = 1")))
                        .getMessage());
    }

    @Test
    void theLatexOfAllTheFormulas() {
        assertEquals("y = \\frac{1}{C - x} \\text{ or } y = 0", solve("y' = y^2").toLatex());
        assertEquals("y = 0", solve("y' = y^2").constantSolutions().stream().map(ExpressionPrinter::print).findFirst()
                .orElseThrow());
    }

    @Test
    void largePowersAndNumbers() {
        assertEquals("y = (x^41 + C)^(1/41)", solve("y' = x^40/y^40").toString());
        assertEquals("y = 1000000000000/(1 + 999999999999*e^(-(x/1000000)))",
                solve("y' = y*(1 - y/10^12)/10^6", "y(0) = 1").toString());
    }
}
