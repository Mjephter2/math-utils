package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.Functions;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Linear equations of order 1 whose coefficients depend on the variable. */
class IntegratingFactorTests {

    private static DifferentialSolution solve(final String equation, final String conditions) {
        return DifferentialEquation.parse(equation).solve(InitialConditions.parse(conditions));
    }

    private static List<String> steps(final String equation) {
        return written(DifferentialEquation.parse(equation).solveWithSteps().steps());
    }

    private static List<String> steps(final String equation, final String conditions) {
        final List<Step> steps = DifferentialEquation.parse(equation).solveWithSteps(InitialConditions.parse(conditions))
                .steps();
        return written(steps);
    }

    private static List<String> written(final List<Step> steps) {
        return steps.stream().map(step -> step.rule().replace("differential.", "") + ": " + step.latex()).toList();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' + 2x*y = x           | y = C*e^(-x^2) + 1/2",
        "x*y' + 2y = x^2         | y = C/x^2 + x^2/4",
        "x*y' - y = x^2*ln(x)    | y = C*x + x^2*ln(x) - x^2",
        "y' + y/x = 1/x^2        | y = C/x + ln(abs(x))/x",
        "y' + y*tan(x) = cos(x)  | y = C*cos(x) + x*cos(x)",
        "y' + y*cot(x) = 2cos(x) | y = C/sin(x) + sin(x)",
        "cos(x)*y' + y*sin(x) = 1 | y = C*cos(x) + sin(x)",
        "(1 + x^2)y' + 2x*y = cos(x) | y = C/(x^2 + 1) + sin(x)/(x^2 + 1)",
        "(x + 1)y' + y = ln(x + 1) | y = C/(x + 1) + ln(x + 1) - 1",
        "(x + 1)y' + 3y = x      | y = C/(x + 1)^3 + x/4 - 1/12",
        "2x*y' + y = x           | y = C/sqrt(x) + x/3",
        "y' + (1 + 1/x)y = 1/x   | y = C*e^(-x)/x + 1/x",
        "y' = x*y                | y = C*e^(x^2/2)",
        "y' = sqrt(2)/x*y        | y = C*e^(sqrt(2)*ln(abs(x)))",
        "y' = y*ln(2x)           | y = C*e^(x*ln(2*x) - x)",
        "y' + 2ln(x)*y/x = 0     | y = C*e^(-ln(x)^2)",
        "dv/dt = -v/t + t        | v = C/t + t^2/3",
        "x*C' = C                | C = K*x",
        // only an integral is left
        "y' = 1/x                | y = C + ln(abs(x))",
        "y' = tan(x)             | y = C - ln(abs(cos(x)))",
        // constant coefficients with other right sides, or with π
        "y' + y = 1/(1 + e^x)    | y = C*e^(-x) + ln(1 + e^x)*e^(-x)",
        "y' = pi*y               | y = C*e^(pi*x)",
        "y' + y = e^(x + 1)      | y = C*e^(-x) + e^(x + 1)/2",
    })
    void theGeneralSolution(final String equation, final String expected) {
        assertEquals(expected, DifferentialEquation.parse(equation).solve().toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' + 2x*y = x            | y(0) = 3   | y = 5*e^(-x^2)/2 + 1/2",
        "x*y' + 2y = x^2          | y(1) = 0   | y = -(1/(4*x^2)) + x^2/4",
        "x*y' + y = e^x           | y(1) = 0   | y = -(e/x) + e^x/x",
        "y' + y*cot(x) = 2cos(x)  | y(1) = 0   | y = -(sin(1)^2/sin(x)) + sin(x)",
        "x^2*y' + x*y = 1         | y(-1) = 2  | y = -(2/x) + ln(abs(x))/x",
        "2x*y' + y = x            | y(4) = 1   | y = -(2/(3*sqrt(x))) + x/3",
        "(x + 1)y' + 3y = x       | y(0) = 0   | y = 1/(12*(x + 1)^3) + x/4 - 1/12",
        "y' = 1/x                 | y(1) = 3   | y = 3 + ln(abs(x))",
        "y' = x*y                 | y(0) = 0   | y = 0",
        "y' + y = 1/(1 + e^x)     | y(0) = 0   | y = -ln(2)*e^(-x) + ln(1 + e^x)*e^(-x)",
    })
    void theSolutionWithAStartingValue(final String equation, final String condition, final String expected) {
        final DifferentialSolution solution = solve(equation, condition);
        assertEquals(expected, solution.toString());
        assertEquals(List.of(), solution.constants());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // the coefficient of y, then the right side
        "1/x                | sin(x)",
        "-3/x               | x^4*e^x",
        "2x                 | x^3",
        "cos(x)             | cos(x)",
        "3/(x + 2)          | sqrt(x + 2)",
        "2x/(x^2 + 1)       | 1/x",
        "tan(x)             | sin(2x)",
        "-1/(2x)            | x + 1/x",
        "1 + 2/x            | e^(-x)*ln(x)",
        "1/(x*(x + 1))      | x",
        "1/(x^2 + 1)        | 0",
        "e^x                | e^(2x)",
        "-1                 | e^x/(e^x + 3)",
        "sqrt(x)            | sqrt(x)",
        "4x/(x^2 + 3)       | 1/(x^2 + 3)",
    })
    void theSolutionFulfillsTheEquationAndTheStartingValue(final String p, final String q) {
        final Random random = new Random(1);
        final DifferentialSolution solution = solve("y' + (" + p + ")*y = " + q, "y(3/4) = 5/2");
        final MultivariateFunction y = solution.function();
        final Variable x = new Variable("x");
        assertEquals(2.5, y.evaluate(Map.of(x, 0.75)), 1e-12);
        final MultivariateFunction derivative = y.partialDerivative(x);
        for (int i = 0; i < 20; i++) {
            final Map<Variable, Double> at = new HashMap<>(Map.of(x, 0.1 + 1.3 * random.nextDouble()));
            final double right = Functions.parse(q + " + 0*x").evaluate(at)
                    - Functions.parse(p + " + 0*x").evaluate(at) * y.evaluate(at);
            assertEquals(right, derivative.evaluate(at), 1e-9 * (1 + Math.abs(right)), solution.toString());
        }
    }

    @Test
    void theStepsWithAnIntegratingFactor() {
        assertEquals(List.of(
                "divideByCoefficient: y' + \\frac{2y}{x} = x",
                "integratingFactor: \\mu = e^{\\int \\frac{2}{x} \\, dx} = e^{2\\ln\\left(\\left|x\\right|\\right)} = x^{2}",
                "productRule: \\left(x^{2}y\\right)' = x^{3}",
                "integrate: x^{2}y = \\int x^{3} \\, dx = \\frac{x^{4}}{4} + C",
                "solveForFunction: y = \\frac{C}{x^{2}} + \\frac{x^{2}}{4}",
                "startingValue: C + \\frac{1}{4} = 0",
                "constant: C = -\\frac{1}{4}",
                "solution: y = -\\frac{1}{4x^{2}} + \\frac{x^{2}}{4}"),
                steps("x*y' + 2y = x^2", "y(1) = 0"));
    }

    @Test
    void sumsAreWrittenInParentheses() {
        assertEquals(List.of(
                "integratingFactor: \\mu = e^{\\int \\left(1 + \\frac{1}{x}\\right) \\, dx} = "
                        + "e^{x + \\ln\\left(\\left|x\\right|\\right)} = x \\cdot e^{x}",
                "productRule: \\left(x \\cdot e^{x} \\cdot y\\right)' = e^{x}",
                "integrate: x \\cdot e^{x} \\cdot y = \\int e^{x} \\, dx = e^{x} + C",
                "solveForFunction: y = \\frac{C \\cdot e^{-x}}{x} + \\frac{1}{x}"),
                steps("y' + (1 + 1/x)*y = 1/x"));
        assertEquals("divideByCoefficient: y' + \\left(1 + \\frac{1}{x}\\right) \\cdot y = 0",
                steps("y' = -(1 + 1/x)*y").get(0));
        assertEquals("productRule: \\left(\\frac{1}{x} \\cdot y\\right)' = e^{x}", steps("y' - y/x = x*e^x").get(1));
    }

    @Test
    void theStepsWithZeroOnTheRightSide() {
        assertEquals(List.of(
                "divideByCoefficient: y' - 2xy = 0",
                "integratingFactor: \\mu = e^{\\int -2x \\, dx} = e^{-x^{2}}",
                "productRule: \\left(e^{-x^{2}} \\cdot y\\right)' = 0",
                "integrate: e^{-x^{2}} \\cdot y = C",
                "solveForFunction: y = C \\cdot e^{x^{2}}",
                "startingValue: C = 5",
                "solution: y = 5e^{x^{2}}"),
                steps("y' = 2x*y", "y(0) = 5"));
    }

    @Test
    void theStepsWhenOnlyAnIntegralIsLeft() {
        assertEquals(List.of("integrate: y = \\int \\frac{1}{x} \\, dx = C + \\ln\\left(\\left|x\\right|\\right)"),
                steps("y' = 1/x"));
    }

    @Test
    void theWordsUseTheNamesInTheEquation() {
        final List<Step> steps = DifferentialEquation.parse("t*v' + v = t").solveWithSteps(
                InitialConditions.parse("v(1) = 1")).steps();
        assertEquals("Bring the equation to the form v' + p(t)v = q(t), with nothing in front of v'.",
                Explanations.of(steps.get(0)));
        assertEquals("Find the integrating factor: e to the power of the integral of p = 1/t.",
                Explanations.of(steps.get(1)));
        assertEquals("Solve for v.", Explanations.of(steps.get(4)));
        assertEquals("Solve it for C.", Explanations.of(steps.get(6)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        "y' + 2x*y = 1       | Solving this equation needs the integral of e^(x^2), for which no formula was found: y' + 2x*y = 1",
        "y' = e^(x^2)*y      | Solving this equation needs the integral of -e^(x^2), for which no formula was found: y' = e^(x^2)*y",
        "y' = 2^x*y          | This differential equation cannot be solved: y' = 2^x*y (Only e can have a power that is not a number)",
        "y' = y/0            | A number in this equation or its solution has no exact form: y' = y/0",
        "y' = x*(sqrt(2) + sqrt(3))*y | A number in this equation or its solution has no exact form: y' = x*(sqrt(2) + sqrt(3))*y",
    })
    void equationsWithNoSolutionThatIsFound(final String text, final String message) {
        final DifferentialEquation equation = DifferentialEquation.parse(text);
        assertEquals(message, assertThrows(UnsupportedOperationException.class, equation::solve).getMessage());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
        // the solution is not defined at 0, or is 0 there for every C
        "x*y' + y = 0 | The value at x = 0 does not give the constant in y = C/x",
        "x*y' = 3y    | The value at x = 0 does not give the constant in y = C*x^3",
    })
    void aStartingValueThatDoesNotGiveTheConstant(final String equation, final String message) {
        assertEquals(message, assertThrows(ArithmeticException.class, () -> solve(equation, "y(0) = 0")).getMessage());
    }

    @Test
    void aStartingPointWhereARootIsNotDefined() {
        assertThrows(UnsupportedOperationException.class, () -> solve("2x*y' + y = x", "y(-1) = 1"));
    }

    @Test
    void theIntegratingFactorOfALogarithmIsAPower() {
        for (final String[] texts : new String[][] {{"ln(abs(x))", "x"}, {"-ln(x)", "1/x"}, {"3ln(x + 1)", "(x + 1)^3"}, {"ln(sin(x))/2", "sqrt(sin(x))"},
            {"ln(2x)", "e^(ln(2*x))"}, {"ln(2)", "e^(ln(2))"}, {"ln(x)^2", "e^(ln(x)^2)"}, {"ln(abs(2x))", "e^(ln(abs(2*x)))"},
            {"sqrt(2)ln(x)", "e^(sqrt(2)*ln(x))"}, {"x*ln(x)", "e^(x*ln(x))"}, {"ln(x)*e^x", "e^(ln(x)*e^x)"}}) {
            assertEquals(texts[1], FormulaText.of(IntegratingFactorSolver.factor(
                    FormulaReader.read(ExpressionParser.parse(texts[0])))));
        }
    }

    @Test
    void largePowers() {
        assertEquals("y = C/x^50 + x^50/100", DifferentialEquation.parse("x*y' + 50y = x^50").solve().toString());
        assertEquals("y = C/(x + 1)^30", DifferentialEquation.parse("(x + 1)y' + 30y = 0").solve().toString());
    }
}
