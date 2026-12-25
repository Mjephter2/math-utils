package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.ComposedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FunctionsTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double TOLERANCE = 1e-12;

    /** The value of the parsed text at the given x. */
    private static double at(final String text, final double x) {
        return Functions.parse(text).evaluate(Map.of(X, x));
    }

    /** The value of the parsed text at the given x and y. */
    private static double at(final String text, final double x, final double y) {
        return Functions.parse(text).evaluate(Map.of(X, x, Y, y));
    }

    /** The value of parsed text that has no variables. */
    private static double constant(final String text) {
        final MultivariateFunction f = Functions.parse(text);
        assertEquals(Set.of(), f.getVariables());
        return f.evaluate(Map.of());
    }

    private static ParseException error(final String text) {
        return assertThrows(ParseException.class, () -> Functions.parse(text));
    }

    @Nested
    class Leaves {

        @Test
        void numbers() {
            assertEquals(2.0, constant("2"));
            assertEquals(0.25, constant(".25"));
        }

        @Test
        void namedConstants() {
            assertEquals(Math.PI, constant("pi"));
            assertEquals(Math.E, constant("e"));
        }

        @Test
        void variables() {
            final MultivariateFunction f = Functions.parse("x_1");
            assertEquals(Set.of(new Variable("x_1")), f.getVariables());
            assertEquals(4.5, f.evaluate(Map.of(new Variable("x_1"), 4.5)));
        }
    }

    @Nested
    class Arithmetic {

        @Test
        void eachOperator() {
            assertEquals(5.0, at("x + 2", 3));
            assertEquals(1.0, at("x - 2", 3));
            assertEquals(6.0, at("x * 2", 3));
            assertEquals(1.5, at("x / 2", 3));
            assertEquals(5.0, at("x + y", 2, 3));
        }

        @Test
        void constantsAreFolded() {
            assertEquals(6.0, constant("2 * 3"));
            assertEquals(-1.0, constant("2 - 3"));
            assertEquals(0.5, constant("1 / 2"));
            assertEquals(7.0, constant("1 + 2 * 3"));
            assertEquals(2 * Math.PI, constant("2 * pi"));
        }

        @Test
        void negation() {
            assertEquals(-3.0, at("-x", 3));
            assertEquals(-2.0, constant("-2"));
            assertEquals(2.0, constant("--2"));
            assertEquals(-9.0, at("-x^2", 3));
            assertEquals(Set.of(X), Functions.parse("-x").getVariables());
        }

        @Test
        void orderOfOperations() {
            assertEquals(1 + 2 * 9.0, at("1 + 2*x^2", 3));
            assertEquals(1.0, at("x - y - 1", 5, 3));
            assertEquals(1.0, at("x / y / 2", 8, 4));
            assertEquals(512.0, constant("2^3^2"));
        }

        @Test
        void foldedValueTooLargeThrows() {
            final ParseException e = error("x + 1e308".replace("1e308", "1" + "0".repeat(308)) + " * 10");
            assertEquals(4, e.getIndex());
        }
    }

    @Nested
    class ImplicitMultiplication {

        @Test
        void operandsSideBySideAreMultiplied() {
            assertEquals(2 * 9 + 3 * 3 * 2.0, at("2x^2 + 3xy", 3, 2));
            assertEquals(8.0, at("(x + 1)(x - 1)", 3));
            assertEquals(3 * Math.sin(2), at("3sin(x)", 2), TOLERANCE);
            assertEquals(2 * Math.PI * 3, at("2pix", 3), TOLERANCE);
        }

        @Test
        void constantsSideBySideAreFolded() {
            assertEquals(2 * Math.PI, constant("2pi"));
            assertEquals(6.0, constant("2(3)"));
        }
    }

    @Nested
    class Division {

        @ParameterizedTest
        @ValueSource(strings = {"1/0", "x/0", "x/(1 - 1)", "x/0.0"})
        void divisionByZeroThrows(final String text) {
            final ParseException e = error(text);
            assertEquals(text.indexOf('/') + 1, e.getIndex());
            assertTrue(e.getMessage().startsWith("Division by zero at index"));
        }

        @Test
        void divisionByAFunctionThatCanBeZero() {
            assertEquals(Double.POSITIVE_INFINITY, at("1/x", 0));
            assertEquals(0.5, at("1/x", 2));
        }
    }

    @Nested
    class FunctionCalls {

        @ParameterizedTest
        @CsvSource({
                "sin, 0.7", "cos, 0.7", "tan, 0.7", "sec, 0.7", "csc, 0.7", "cot, 0.7", "arctan, 0.7",
                "exp, 0.7", "ln, 0.7", "log, 0.7", "sqrt, 0.7", "abs, -0.7", "floor, 2.7", "ceil, 2.7"})
        void eachFunctionOfAVariable(final String name, final double x) {
            final double expected = switch (name) {
                case "sin" -> Math.sin(x);
                case "cos" -> Math.cos(x);
                case "tan" -> Math.tan(x);
                case "sec" -> 1 / Math.cos(x);
                case "csc" -> 1 / Math.sin(x);
                case "cot" -> 1 / Math.tan(x);
                case "arctan" -> Math.atan(x);
                case "exp" -> Math.exp(x);
                case "ln" -> Math.log(x);
                case "log" -> Math.log10(x);
                case "sqrt" -> Math.sqrt(x);
                case "floor" -> Math.floor(x);
                case "ceil" -> Math.ceil(x);
                default -> Math.abs(x);
            };
            final MultivariateFunction f = Functions.parse(name + "(x)");
            assertInstanceOf(ComposedFunction.class, f);
            assertEquals(Set.of(X), f.getVariables());
            assertEquals(expected, f.evaluate(Map.of(X, x)), TOLERANCE);
        }

        @Test
        void functionOfSeveralVariables() {
            assertEquals(4 + Math.sin(6), at("x^2 + sin(x*y)", 2, 3), TOLERANCE);
            assertEquals(Set.of(X, Y), Functions.parse("x^2 + sin(x*y)").getVariables());
        }

        @Test
        void nestedFunctions() {
            assertEquals(Math.sqrt(Math.log(Math.abs(-3 - 1))), at("sqrt(ln(abs(x - 1)))", -3), TOLERANCE);
        }

        @Test
        void functionsOfConstantsAreFolded() {
            assertEquals(0.0, constant("sin(pi)"));
            assertEquals(-1.0, constant("cos(pi)"));
            assertEquals(1.0, constant("ln(e)"));
            assertEquals(3.0, constant("log(1000)"), TOLERANCE);
            assertEquals(2.0, constant("sqrt(4)"));
            assertEquals(5.0, constant("abs(-5)"));
            assertEquals(Math.PI / 4, constant("arctan(1)"));
            assertEquals(1.0, constant("exp(0)"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"ln(0)", "ln(-1)", "log(0)", "sqrt(-1)", "tan(pi/2)", "csc(0)", "cot(0)",
                "exp(1000)", "sec(pi/2)"})
        void functionsOfConstantsWithNoFiniteValueThrow(final String text) {
            final ParseException e = error("1 + " + text);
            assertEquals(4, e.getIndex());
            assertEquals(text + " is not a finite real number at index 4 in \"1 + " + text + "\"", e.getMessage());
        }
    }

    @Nested
    class Powers {

        @Test
        void wholePowerOfAVariableIsAPolynomial() {
            final MultivariateFunction f = Functions.parse("x^3");
            assertInstanceOf(MultivariatePolynomial.class, f);
            assertEquals(-8.0, f.evaluate(Map.of(X, -2.0)));
            assertInstanceOf(MultivariatePolynomial.class, Functions.parse("(x)^2"));
        }

        @Test
        void firstPowerIsTheBase() {
            assertInstanceOf(MultivariatePolynomial.class, Functions.parse("x^1"));
            assertEquals(Math.sin(2), at("sin(x)^1", 2));
        }

        @Test
        void zerothPowerIsOne() {
            assertEquals(1.0, constant("x^0"));
            assertEquals(1.0, constant("sin(x)^(1 - 1)"));
            assertEquals(1.0, constant("0^0"));
        }

        @Test
        void wholePowerOfAnExpression() {
            assertEquals(9.0, at("(x + 1)^2", 2));
            assertEquals(Math.pow(Math.sin(2), 2), at("sin(x)^2", 2), TOLERANCE);
            assertEquals(64.0, at("(x^2)^3", 2));
            assertEquals(36.0, at("(x*y)^2", 2, 3));
        }

        @Test
        void negativeWholePowers() {
            assertEquals(0.25, at("x^-2", 2));
            assertEquals(-0.5, at("x^-1", -2));
            assertEquals(1 / 9.0, at("(x + 1)^-2", 2), TOLERANCE);
        }

        @Test
        void halfPowerIsTheSquareRoot() {
            assertEquals(3.0, at("x^0.5", 9));
            assertEquals(3.0, at("x^(1/2)", 9));
        }

        @Test
        void otherConstantPowersNeedAPositiveBase() {
            assertEquals(8.0, at("x^1.5", 4), TOLERANCE);
            assertEquals(2.0, at("x^(1/3)", 8), TOLERANCE);
            assertTrue(Double.isNaN(at("x^1.5", -4)));
        }

        @Test
        void exponentsTooLargeForAWholeNumber() {
            assertEquals(1.0, at("x^3000000000", 1), TOLERANCE);
            assertEquals(1.0, at("x^-3000000000", 1), TOLERANCE);
        }

        @Test
        void constantBaseAndVariableExponent() {
            assertEquals(8.0, at("2^x", 3), TOLERANCE);
            assertEquals(Math.exp(2), at("e^x", 2), TOLERANCE);
            assertEquals(1.0, at("1^x", 5), TOLERANCE);
            assertEquals(0.25, at("2^-x", 2), TOLERANCE);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0^x", "(-2)^x", "(0 - 1)^(x + 1)"})
        void variableExponentWithABaseThatIsNotPositiveThrows(final String text) {
            final ParseException e = error(text);
            assertEquals(0, e.getIndex());
            assertTrue(e.getMessage().startsWith("A power with a variable exponent needs a positive base"));
        }

        @Test
        void variableBaseAndExponent() {
            assertEquals(4.0, at("x^x", 2), TOLERANCE);
            assertEquals(8.0, at("x^y", 2, 3), TOLERANCE);
            assertEquals(Math.pow(Math.E, Math.sin(1)), at("(x + 1)^sin(y)", Math.E - 1, 1), TOLERANCE);
        }

        @Test
        void constantPowers() {
            assertEquals(8.0, constant("2^3"));
            assertEquals(0.5, constant("2^-1"));
            assertEquals(-8.0, constant("(-2)^3"));
            assertEquals(3.0, constant("9^0.5"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0^-1", "(-8)^(1/3)", "10^400"})
        void constantPowersWithNoFiniteValueThrow(final String text) {
            final ParseException e = error("x + " + text);
            assertEquals(4, e.getIndex());
            assertEquals(text + " is not a finite real number at index 4 in \"x + " + text + "\"", e.getMessage());
        }
    }

    @Nested
    class Calculus {

        @Test
        void partialDerivatives() {
            final MultivariateFunction f = Functions.parse("x^2*y + sin(x*y)");
            final Map<Variable, Double> point = Map.of(X, 1.0, Y, 2.0);
            assertEquals(2 * 1 * 2 + 2 * Math.cos(2), f.partialDerivative(X).evaluate(point), TOLERANCE);
            assertEquals(1 + 1 * Math.cos(2), f.partialDerivative(Y).evaluate(point), TOLERANCE);
        }

        @Test
        void derivativeOfAVariablePower() {
            final MultivariateFunction f = Functions.parse("x^x");
            // d/dx x^x = x^x (ln x + 1)
            assertEquals(4 * (Math.log(2) + 1), f.partialDerivative(X).evaluate(Map.of(X, 2.0)), 1e-9);
        }
    }

    @Nested
    class Text {

        @Test
        void nullThrows() {
            assertThrows(NullPointerException.class, () -> Functions.parse(null));
        }

        @Test
        void syntaxErrorsThrow() {
            assertEquals(4, error("x + ").getIndex());
            assertEquals(0, error("").getIndex());
        }
    }

    @Nested
    class LargeInputs {

        @Test
        @Timeout(10)
        void polynomialOfTenThousandTerms() {
            final StringBuilder text = new StringBuilder("1");
            for (int i = 1; i < 10_000; i++) {
                text.append(" + x^").append(i % 7);
            }
            // 1 + Σ x^(i mod 7) at x = 1 is 10,000
            assertEquals(10_000.0, at(text.toString(), 1));
        }

        @Test
        @Timeout(10)
        void thousandsOfFunctionCalls() {
            final String text = "sin(x)^2 + cos(x)^2 + ".repeat(2_000) + "0";
            assertEquals(2_000.0, at(text, 0.3), 1e-9);
        }

        @Test
        @Timeout(10)
        void deeplyNestedFunctions() {
            final int levels = ExpressionParser.MAX_NESTING - 1;
            final String text = "sin(".repeat(levels) + "x" + ")".repeat(levels);
            double expected = 0.5;
            for (int i = 0; i < levels; i++) {
                expected = Math.sin(expected);
            }
            assertEquals(expected, at(text, 0.5), TOLERANCE);
        }

        @Test
        @Timeout(10)
        void tenThousandLettersInARow() {
            assertEquals(1.0, at("x".repeat(10_000), 1));
            assertEquals(Math.pow(1.0001, 10_000), at("x".repeat(10_000), 1.0001), 1e-9);
        }

        @Test
        @Timeout(10)
        void longConstantSumIsFolded() {
            assertEquals(100_000.0, constant("1" + " + 1".repeat(99_999)));
        }
    }
}
