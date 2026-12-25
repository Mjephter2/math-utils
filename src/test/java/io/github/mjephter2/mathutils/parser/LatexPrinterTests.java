package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
        @CsvSource({"x, x", "x1, x_{1}", "x_1, x_{1}", "y22, y_{22}", "theta, \\theta", "\u03b8, \\theta",
                "\u03c0, \\pi", "2\u03b8, 2\\theta"})
        void parsedVariables(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @Test
        void aVariableOfSeveralLettersIsOneWord() {
            final Expression speed = new Expression.VariableReference(
                    new Variable("speed"), 0, 5);
            assertEquals("\\mathit{speed}", LatexPrinter.print(speed));
            assertEquals("0.5\\mathit{speed}",
                    LatexPrinter.print(new BinaryOperation(Operator.MULTIPLY, number(0.5), speed, 0, 1)));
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
                "floor(x/2)^2 + 1 # \\left\\lfloor \\frac{x}{2}\\right\\rfloor^{2} + 1",
                "2ceil(x) # 2\\left\\lceil x\\right\\rceil",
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
                "x * y | xy",
                "(x + 1) * (x - 1) | \\left(x + 1\\right) \\cdot \\left(x - 1\\right)",
                "x * (y * z) | x \\cdot \\left(yz\\right)",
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
                "x ^ 2 * y | x^{2}y",
                "-x | -x",
                "-(x + 1) | -\\left(x + 1\\right)",
                "-(x * y) | -\\left(xy\\right)",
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
                "xy | xy",
                "-2 * x | -2x",
                "-3 * sin(x) | -3\\sin\\left(x\\right)",
                "-x * y | -xy"})
        void aNumberSitsBesideWhatItMultiplies(final String text, final String expected) {
            assertEquals(expected, latex(text));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "x * y * z | xyz",
                "2 * x * y | 2xy",
                "-2 * x * y | -2xy",
                "x * y ^ 2 | xy^{2}",
                "x ^ 2 * y ^ 3 | x^{2}y^{3}",
                "-(x ^ 2) * y | -x^{2}y",
                "x * pi | x \\cdot \\pi",
                "-x * pi | -x \\cdot \\pi",
                "x * e ^ y | x \\cdot e^{y}",
                "x * sin(y) | x \\cdot \\sin\\left(y\\right)",
                "sin(x) * y | \\sin\\left(x\\right) \\cdot y",
                "2 * sin(x) * y | 2\\sin\\left(x\\right) \\cdot y",
                "(x + 1) * y | \\left(x + 1\\right) \\cdot y",
                "x * (y + 1) | x \\cdot \\left(y + 1\\right)"})
        void aVariableSitsBesideAVariableBeforeIt(final String text, final String expected) {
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
