package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LatexPrinterTests {

    private static String latex(final String text) {
        return LatexPrinter.print(ExpressionParser.parse(text));
    }

    private static NumberLiteral number(final double value) {
        return new NumberLiteral(value, 0, 1);
    }

    @Nested
    class Atoms {

        @ParameterizedTest
        @CsvSource({"2, 2", "2.50, 2.5", "0.5, 0.5", "0, 0", "0.00001, 0.00001",
                "100000000000000000000, 100000000000000000000", "pi, \\pi", "e, e"})
        void numbersAndConstants(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @ParameterizedTest
        @CsvSource({"x, x", "x1, x_{1}", "x_1, x_{1}", "y22, y_{22}"})
        void parsedVariables(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @ParameterizedTest
        @CsvSource({"x, x", "speed, \\mathit{speed}", "x1, x_{1}", "x_1, x_{1}", "theta, \\theta",
                "Omega, \\Omega", "theta2, \\theta_{2}", "v_max, v_{max}", "rate_2, \\mathit{rate}_{2}"})
        void variableNames(final String name, final String expected) {
            assertEquals(expected, LatexPrinter.variable(name));
        }

        @Test
        void aVariableOfSeveralLettersIsOneWord() {
            final Expression speed = new Expression.VariableReference(
                    new Variable("speed"), 0, 5);
            assertEquals("\\mathit{speed}", LatexPrinter.print(speed));
            assertEquals("0.5\\mathit{speed}",
                    LatexPrinter.print(new BinaryOperation(Operator.MULTIPLY, number(0.5), speed, 0, 1)));
        }

        @Test
        void aSubscriptKeepsLaterUnderscoresEscaped() {
            assertEquals("a_{b\\_c}", LatexPrinter.variable("a_b_c"));
        }

        @Test
        void aNameOfDigitsKeepsItsFirstDigitAsTheBase() {
            assertEquals("1_{2}", LatexPrinter.variable("12"));
        }

        @Test
        void missingVariableNameThrows() {
            assertThrows(IllegalArgumentException.class, () -> LatexPrinter.variable(null));
            assertThrows(IllegalArgumentException.class, () -> LatexPrinter.variable(""));
        }

        @Test
        void numbersAreWrittenInFull() {
            assertEquals("0.000000000000000000001", LatexPrinter.number(1e-21));
            assertEquals("-3", LatexPrinter.number(-3));
            assertEquals("0", LatexPrinter.number(-0.0));
        }

        @ParameterizedTest
        @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        void nonFiniteNumbersThrow(final double value) {
            assertThrows(IllegalArgumentException.class, () -> LatexPrinter.number(value));
        }
    }

    @Nested
    class Functions {

        @ParameterizedTest
        @CsvSource(delimiter = '#', value = {
                "sin(x) # \\sin\\left(x\\right)",
                "cos(x) # \\cos\\left(x\\right)",
                "tan(x) # \\tan\\left(x\\right)",
                "sec(x) # \\sec\\left(x\\right)",
                "csc(x) # \\csc\\left(x\\right)",
                "cot(x) # \\cot\\left(x\\right)",
                "arctan(x) # \\arctan\\left(x\\right)",
                "exp(x) # \\exp\\left(x\\right)",
                "ln(x) # \\ln\\left(x\\right)",
                "log(x) # \\log\\left(x\\right)",
                "sqrt(x + 1) # \\sqrt{x + 1}",
                "abs(x - 1) # \\left|x - 1\\right|",
                "sin(cos(x)) # \\sin\\left(\\cos\\left(x\\right)\\right)"})
        void everyFunction(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }
    }

    @Nested
    class Operations {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "x + 1 | x + 1",
                "x - 1 | x - 1",
                "x - (y - z) | x - \\left(y - z\\right)",
                "x + (y + z) | x + \\left(y + z\\right)",
                "(x + y) + z | x + y + z",
                "x * y | x \\cdot y",
                "(x + 1) * (x - 1) | \\left(x + 1\\right) \\cdot \\left(x - 1\\right)",
                "x * (y * z) | x \\cdot \\left(y \\cdot z\\right)",
                "x * -y | x \\cdot \\left(-y\\right)",
                "x - -y | x - \\left(-y\\right)",
                "x / y | \\frac{x}{y}",
                "(x + 1) / (x - 1) | \\frac{x + 1}{x - 1}",
                "x * (y / z) | x \\cdot \\frac{y}{z}",
                "x - y / z | x - \\frac{y}{z}",
                "-(x / y) | -\\frac{x}{y}",
                "x ^ 2 | x^{2}",
                "x ^ (y + 1) | x^{y + 1}",
                "x ^ 2 ^ 3 | x^{2^{3}}",
                "(x ^ 2) ^ 3 | \\left(x^{2}\\right)^{3}",
                "(x + 1) ^ 2 | \\left(x + 1\\right)^{2}",
                "(-x) ^ 2 | \\left(-x\\right)^{2}",
                "(x / y) ^ 2 | \\left(\\frac{x}{y}\\right)^{2}",
                "sin(x) ^ 2 | \\sin\\left(x\\right)^{2}",
                "x ^ 2 * y | x^{2} \\cdot y",
                "-x | -x",
                "-(x + 1) | -\\left(x + 1\\right)",
                "-(x * y) | -\\left(x \\cdot y\\right)",
                "-x ^ 2 | -x^{2}",
                "-(-x) | -\\left(-x\\right)"})
        void operationsAndParentheses(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "2 * x | 2x",
                "2 * x ^ 2 | 2x^{2}",
                "3 * pi | 3\\pi",
                "2 * e ^ x | 2e^{x}",
                "3 * sin(x) | 3\\sin\\left(x\\right)",
                "2 * 3 | 2 \\cdot 3",
                "2 * 3 ^ 2 | 2 \\cdot 3^{2}",
                "2 * sin(x) ^ 2 | 2 \\cdot \\sin\\left(x\\right)^{2}",
                "2 * (x + 1) | 2 \\cdot \\left(x + 1\\right)",
                "x * 2 | x \\cdot 2",
                "2 * x ^ 2 + 3 * x - 2 | 2x^{2} + 3x - 2",
                "2x | 2x",
                "xy | x \\cdot y"})
        void aNumberSitsBesideWhatItMultiplies(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @Test
        @Timeout(10)
        void deepTreesDoNotOverflowTheStack() {
            Expression sum = ExpressionParser.parse("x");
            for (int i = 0; i < 100_000; i++) {
                sum = new BinaryOperation(Operator.ADD, sum, number(1), 0, 1);
            }
            assertEquals("x" + " + 1".repeat(100_000), LatexPrinter.print(sum));
        }

        @Test
        void nullExpressionThrows() {
            assertThrows(NullPointerException.class, () -> LatexPrinter.print((Expression) null));
        }
    }

    @Nested
    class Relations {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "x ^ 2 = 4 | x^{2} = 4",
                "x < 1 | x < 1",
                "x <= 1 | x \\le 1",
                "x > 1 | x > 1",
                "x >= 1 | x \\ge 1",
                "2 * x + 1 = x / 2 | 2x + 1 = \\frac{x}{2}"})
        void everySign(final String text, final String expected) {
            assertEquals(expected, LatexPrinter.print(ExpressionParser.parseRelation(text)));
        }

        @Test
        void nullRelationThrows() {
            assertThrows(NullPointerException.class, () -> LatexPrinter.print((Relation) null));
        }
    }
}
