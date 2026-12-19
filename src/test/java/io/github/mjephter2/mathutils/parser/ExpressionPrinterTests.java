package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpressionPrinterTests {

    /** The tree's shape with every operation in brackets and no places in the text. */
    private static String shape(final Expression expression) {
        if (expression instanceof NumberLiteral number) {
            return String.valueOf(number.value());
        }
        if (expression instanceof Constant constant) {
            return constant.constant().constantName();
        }
        if (expression instanceof VariableReference variable) {
            return variable.variable().getName();
        }
        if (expression instanceof Negation negation) {
            return "[-" + shape(negation.operand()) + "]";
        }
        if (expression instanceof FunctionCall call) {
            return call.function().functionName() + "[" + shape(call.argument()) + "]";
        }
        final BinaryOperation operation = (BinaryOperation) expression;
        return "[" + shape(operation.left()) + " " + operation.operator().symbol() + " "
                + shape(operation.right()) + "]";
    }

    private static String printed(final String text) {
        return ExpressionPrinter.print(ExpressionParser.parse(text));
    }

    @Nested
    class Atoms {

        @ParameterizedTest
        @CsvSource({"2, 2", "2.50, 2.5", "0.5, 0.5", ".5, 0.5", "0.00001, 0.00001", "007, 7", "0, 0",
                "100000000000000000000, 100000000000000000000", "pi, pi", "e, e", "x_1, x_1", "y2, y2"})
        void numbersConstantsAndVariables(final String text, final String expected) {
            assertEquals(expected, printed(text));
        }

        @Test
        void numbersAreWrittenWithoutAnExponent() {
            assertEquals("0.000000000000000000001", ExpressionPrinter.print(new NumberLiteral(1e-21, 0, 1)));
            assertEquals("1" + "0".repeat(300), ExpressionPrinter.print(new NumberLiteral(1e300, 0, 1)));
        }

        @Test
        void functionCalls() {
            assertEquals("sin(x)", printed("sin( x )"));
            assertEquals("sqrt(ln(abs(x - 1)))", printed("sqrt(ln(abs(x-1)))"));
        }
    }

    @Nested
    class Parentheses {

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "x+y+z | x + y + z",
                "x + (y + z) | x + (y + z)",
                "(x - y) - z | x - y - z",
                "x - (y - z) | x - (y - z)",
                "x - (y + z) | x - (y + z)",
                "x*y*z | x*y*z",
                "x*(y*z) | x*(y*z)",
                "x/(y*z) | x/(y*z)",
                "x/y/z | x/y/z",
                "(x + 1)*2 | (x + 1)*2",
                "2*(x + 1) | 2*(x + 1)",
                "x + y*z | x + y*z",
                "(x + y)/z | (x + y)/z",
                "x*y + z | x*y + z",
                "2x | 2*x",
                "(x+1)(x-1) | (x + 1)*(x - 1)",
                "((x)) | x",
                "x^2 + sin(x*y) | x^2 + sin(x*y)"})
        void sumsAndProducts(final String text, final String expected) {
            assertEquals(expected, printed(text));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "-x | -x",
                "--x | --x",
                "-x^2 | -x^2",
                "(-x)^2 | (-x)^2",
                "-(x + 1) | -(x + 1)",
                "-(x*y) | -(x*y)",
                "-x*y | -x*y",
                "-x + y | -x + y",
                "x + -y | x + (-y)",
                "x - -y | x - (-y)",
                "x*-y | x*(-y)",
                "x/-y | x/(-y)",
                "-sin(x) | -sin(x)"})
        void negations(final String text, final String expected) {
            assertEquals(expected, printed(text));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "2^3^2 | 2^3^2",
                "(2^3)^2 | (2^3)^2",
                "2^-1 | 2^(-1)",
                "x^(y + 1) | x^(y + 1)",
                "x^(2y) | x^(2*y)",
                "(x + 1)^2 | (x + 1)^2",
                "(2*x)^2 | (2*x)^2",
                "sin(x)^2 | sin(x)^2",
                "(x^2)^3 | (x^2)^3",
                "pi^e | pi^e",
                "2^x^-y | 2^x^(-y)"})
        void powers(final String text, final String expected) {
            assertEquals(expected, printed(text));
        }
    }

    @Nested
    class RoundTrips {

        @ParameterizedTest
        @ValueSource(strings = {"x - (y - (z - w))", "-(-(-x))^2", "2^-x^-y", "((x+1)/(x-1))^(1/2)",
                "1/2x", "x^2y", "-2x + 3sin(x)cos(x) - e^(-x^2/2)", "a/(b/(c/d))", "(a-b)-(c-d)",
                "--x*--y", "x^(-(y+1))", "arctan(x/y)^-2"})
        void printedTextReadsBackToTheSameShape(final String text) {
            final Expression tree = ExpressionParser.parse(text);
            final String printed = ExpressionPrinter.print(tree);
            assertEquals(shape(tree), shape(ExpressionParser.parse(printed)));
            assertEquals(printed, printed(printed));
        }

        @Test
        void treesBuiltWithoutText() {
            final Expression x = new VariableReference(new Variable("x"), 0, 1);
            final Expression tree = new BinaryOperation(Operator.MULTIPLY, new Negation(x, 0, 1),
                    new BinaryOperation(Operator.SUBTRACT, x, new NumberLiteral(1, 0, 1), 0, 1), 0, 1);
            assertEquals("-x*(x - 1)", ExpressionPrinter.print(tree));
        }
    }

    @Nested
    class Relations {

        @Test
        void bothSidesWithTheSign() {
            assertEquals("x^2 = 4", ExpressionPrinter.print(ExpressionParser.parseRelation("x^2=4")));
            assertEquals("2*x + 1 <= 5", ExpressionPrinter.print(ExpressionParser.parseRelation("2x+1<=5")));
            assertEquals("-x > 2*(x - 1)", ExpressionPrinter.print(ExpressionParser.parseRelation("-x>2(x-1)")));
        }

        @Test
        void nullThrows() {
            assertThrows(NullPointerException.class, () -> ExpressionPrinter.print((Relation) null));
            assertThrows(NullPointerException.class, () -> ExpressionPrinter.print((Expression) null));
        }
    }

    @Nested
    class LargeInputs {

        @Test
        @Timeout(5)
        void sumOfOneHundredThousandTerms() {
            final String text = "x" + " + x".repeat(99_999);
            assertEquals(text, printed(text));
        }

        @Test
        @Timeout(5)
        void deepestNesting() {
            final int levels = ExpressionParser.MAX_NESTING - 1;
            final String text = "sin(".repeat(levels) + "x" + ")".repeat(levels);
            assertEquals(text, printed(text));
            final String nestedSums = "x - (".repeat(levels - 2) + "x - x" + ")".repeat(levels - 2);
            assertEquals(nestedSums, printed(nestedSums));
        }

        @Test
        @Timeout(5)
        void longImplicitProduct() {
            assertEquals("x*y" + "*x*y".repeat(49_999), printed("xy".repeat(50_000)));
        }
    }
}
