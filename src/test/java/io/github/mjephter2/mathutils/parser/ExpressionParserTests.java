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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpressionParserTests {

    /** The tree written with every operation in parentheses, such as "(x + 1)". */
    private static String show(final Expression expression) {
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
            return "(-" + show(negation.operand()) + ")";
        }
        if (expression instanceof FunctionCall call) {
            return call.function().functionName() + "[" + show(call.argument()) + "]";
        }
        final BinaryOperation operation = (BinaryOperation) expression;
        return "(" + show(operation.left()) + " " + operation.operator().symbol() + " "
                + show(operation.right()) + ")";
    }

    private static String parsed(final String text) {
        return show(ExpressionParser.parse(text));
    }

    private static ParseException error(final String text) {
        return assertThrows(ParseException.class, () -> ExpressionParser.parse(text));
    }

    @Nested
    class GreekLetters {

        // A lowercase Greek letter is a one-letter variable.
        @Test
        void greekVariables() {
            assertEquals("((2.0 * \u03b8) + \u03b1)", parsed("2\u03b8 + \u03b1"));
            assertEquals("(\u03c9_1 * \u03b2)", parsed("\u03c9_1 \u03b2"));
            assertEquals("(\u03b1 ^ 2.0)", parsed("\u03b1^2"));
        }

        // theta is spelled out θ, not a product of five letters, and keeps digits and subscripts.
        @Test
        void spelledTheta() {
            assertEquals(new VariableReference(new Variable("\u03b8"), 4, 9), ((FunctionCall) ExpressionParser.parse("cos(theta)")).argument());
            assertEquals("(\u03b8_1 + \u03b82)", parsed("theta_1 + theta2"));
            assertEquals("(\u03b8 * x)", parsed("thetax"));
            assertEquals("(2.0 * cos[\u03b8])", parsed("2cos(theta)"));
        }

        // π is the constant pi.
        @Test
        void piSymbol() {
            assertEquals(new Constant(MathConstant.PI, 0, 1), ExpressionParser.parse("\u03c0"));
            assertEquals("((2.0 * pi) * \u03b8)", parsed("2\u03c0\u03b8"));
        }

        // Letters outside the Greek range stay errors.
        @Test
        void otherSymbols() {
            assertEquals(0, error("\u0391").getMessage().indexOf("Unexpected character"));
            assertEquals(0, error("\u03ca").getMessage().indexOf("Unexpected character"));
        }
    }

    @Nested
    class Numbers {

        @Test
        void wholeNumber() {
            assertEquals(new NumberLiteral(42, 0, 2), ExpressionParser.parse("42"));
        }

        @Test
        void decimalNumbers() {
            assertEquals("0.5", parsed("0.5"));
            assertEquals("0.5", parsed(".5"));
            assertEquals("3.0", parsed("3."));
            assertEquals("3.14159", parsed("3.14159"));
        }

        @Test
        void zeroAndLeadingZeros() {
            assertEquals("0.0", parsed("0"));
            assertEquals("7.0", parsed("007"));
        }

        @Test
        void largestNumbersThatFitInADouble() {
            assertEquals(new NumberLiteral(1e308, 0, 309), ExpressionParser.parse("1" + "0".repeat(308)));
        }

        @Test
        void numberTooLargeForADoubleThrows() {
            final ParseException e = error("1 + 1" + "0".repeat(400));
            assertEquals(4, e.getIndex());
        }

        @Test
        void aDotWithoutDigitsThrows() {
            assertEquals(2, error("x+.").getIndex());
            assertEquals(0, error(". 5").getIndex());
        }

        @Test
        void twoDecimalPointsThrow() {
            // 1.2.3 reads as the number 1.2 followed by the number .3
            assertEquals(3, error("1.2.3").getIndex());
        }
    }

    @Nested
    class Names {

        @Test
        void singleLetterVariables() {
            assertEquals(new VariableReference(new Variable("x"), 0, 1), ExpressionParser.parse("x"));
            assertEquals("Q", parsed("Q"));
        }

        @Test
        void variablesWithDigitsAndSubscripts() {
            assertEquals("x2", parsed("x2"));
            assertEquals("x_1", parsed("x_1"));
            assertEquals("y12_ab3", parsed("y12_ab3"));
            assertEquals("e2", parsed("e2"));
            assertEquals("e_1", parsed("e_1"));
        }

        @Test
        void lettersAreCaseSensitive() {
            assertEquals("(x + X)", parsed("x + X"));
        }

        @ParameterizedTest
        @EnumSource(MathConstant.class)
        void constants(final MathConstant constant) {
            assertEquals(new Constant(constant, 0, constant.constantName().length()),
                    ExpressionParser.parse(constant.constantName()));
        }

        @Test
        void constantNamesAreCaseSensitive() {
            assertEquals("E", parsed("E"));
            assertEquals("(P * I)", parsed("PI"));
            assertEquals("(P * i)", parsed("Pi"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"pi2", "sin2", "ln_1", "exp3"})
        void functionAndConstantNamesWithDigitsOrSubscriptsThrow(final String name) {
            final ParseException e = error("1 + " + name);
            assertEquals(4, e.getIndex());
            assertEquals("Unknown name '" + name + "'; only a one-letter variable can be followed by digits "
                    + "or a subscript, such as x2 or x_1 at index 4 in \"1 + " + name + "\"", e.getMessage());
        }

        @Test
        void digitsAndSubscriptsBelongToTheLastName() {
            assertEquals("(a * b_1)", parsed("ab_1"));
            assertEquals("(e * x2)", parsed("ex2"));
            assertEquals(1, error("xpi2").getIndex());
        }

        @Test
        void emptySubscriptThrows() {
            assertEquals(2, error("x_").getIndex());
            assertEquals(2, error("x_ + 1").getIndex());
        }
    }

    @Nested
    class Operators {

        @Test
        void eachOperator() {
            assertEquals("(x + 1.0)", parsed("x + 1"));
            assertEquals("(x - 1.0)", parsed("x - 1"));
            assertEquals("(x * 2.0)", parsed("x * 2"));
            assertEquals("(x / 2.0)", parsed("x / 2"));
            assertEquals("(x ^ 2.0)", parsed("x ^ 2"));
        }

        @Test
        void productsBeforeSums() {
            assertEquals("(1.0 + (2.0 * x))", parsed("1 + 2*x"));
            assertEquals("((x / 2.0) - 1.0)", parsed("x/2 - 1"));
        }

        @Test
        void powersBeforeProducts() {
            assertEquals("(2.0 * (x ^ 3.0))", parsed("2*x^3"));
            assertEquals("((x ^ 2.0) / y)", parsed("x^2/y"));
        }

        @Test
        void sumsAndProductsGroupFromTheLeft() {
            assertEquals("((x - y) - z)", parsed("x - y - z"));
            assertEquals("((x + y) - z)", parsed("x + y - z"));
            assertEquals("((8.0 / 4.0) / 2.0)", parsed("8/4/2"));
            assertEquals("((x / y) * z)", parsed("x / y * z"));
        }

        @Test
        void powersGroupFromTheRight() {
            assertEquals("(2.0 ^ (3.0 ^ 2.0))", parsed("2^3^2"));
        }

        @Test
        void leadingMinusAppliesAfterPowers() {
            assertEquals("(-(x ^ 2.0))", parsed("-x^2"));
            assertEquals("((-x) * y)", parsed("-x*y"));
            assertEquals("((-x) + y)", parsed("-x + y"));
        }

        @Test
        void negativeExponents() {
            assertEquals("(2.0 ^ (-1.0))", parsed("2^-1"));
            assertEquals("(x ^ (-(y ^ 2.0)))", parsed("x^-y^2"));
        }

        @Test
        void signsAfterOperators() {
            assertEquals("(x - (-1.0))", parsed("x - -1"));
            assertEquals("(x * (-y))", parsed("x * -y"));
            assertEquals("(x + y)", parsed("x + +y"));
        }

        @Test
        void repeatedSigns() {
            assertEquals("(-(-x))", parsed("--x"));
            assertEquals("(-x)", parsed("+-+x"));
            assertEquals("x", parsed("+x"));
        }

        @Test
        void negationSpansFromTheMinusSign() {
            assertEquals(new Negation(new VariableReference(new Variable("x"), 2, 3), 0, 3),
                    ExpressionParser.parse("- x"));
        }

        @Test
        void missingOperandThrows() {
            assertEquals(4, error("x + ").getIndex());
            assertEquals(4, error("x * * y").getIndex());
            assertEquals(0, error("* x").getIndex());
            assertEquals(2, error("x^").getIndex());
        }

        @Test
        void numberAfterAnOperandThrows() {
            assertEquals(2, error("x 2").getIndex());
            assertEquals(5, error("(x+1)2").getIndex());
            assertEquals(6, error("sin(x)2").getIndex());
            assertEquals(2, error("2 3").getIndex());
            assertEquals("Unexpected '3' at index 2 in \"2 3\"", error("2 3").getMessage());
        }
    }

    @Nested
    class ImplicitMultiplication {

        @Test
        void numberTimesName() {
            assertEquals("(2.0 * x)", parsed("2x"));
            assertEquals("(2.0 * x)", parsed("2 x"));
            assertEquals("(2.0 * pi)", parsed("2pi"));
            assertEquals("(0.5 * x_1)", parsed(".5x_1"));
        }

        @Test
        void numberTimesFunction() {
            assertEquals("(3.0 * sin[x])", parsed("3sin(x)"));
            assertEquals("(3.0 * sin[x])", parsed("3 sin(x)"));
        }

        @Test
        void operandTimesParentheses() {
            assertEquals("(2.0 * (x + 1.0))", parsed("2(x + 1)"));
            assertEquals("((x + 1.0) * (x - 1.0))", parsed("(x + 1)(x - 1)"));
            assertEquals("(x * y)", parsed("x(y)"));
            assertEquals("(sin[x] * (x + 1.0))", parsed("sin(x)(x + 1)"));
        }

        @Test
        void operandTimesName() {
            assertEquals("((x + 1.0) * x)", parsed("(x + 1)x"));
            assertEquals("(sin[x] * cos[x])", parsed("sin(x)cos(x)"));
            assertEquals("(x * y)", parsed("x y"));
        }

        @Test
        void lettersInARowAreMultiplied() {
            assertEquals("(x * y)", parsed("xy"));
            assertEquals("((a * b) * c)", parsed("abc"));
            assertEquals("((2.0 * x) * y)", parsed("2xy"));
            assertEquals("(x * y2)", parsed("xy2"));
        }

        @Test
        void longestFunctionOrConstantNameIsReadFirst() {
            assertEquals("(x * sin[y])", parsed("xsin(y)"));
            assertEquals("(pi * x)", parsed("pix"));
            assertEquals("(x * pi)", parsed("xpi"));
            assertEquals("(e * x)", parsed("ex"));
            assertEquals("exp[x]", parsed("exp(x)"));
            assertEquals("(e * (x * p))", parsed("e(xp)"));
            assertEquals("(a * arctan[x])", parsed("aarctan(x)"));
            assertEquals("(((l * o) * n) * x)", parsed("lon(x)"));
        }

        @Test
        void namesEndingWithAFunctionNeedParentheses() {
            assertEquals(4, error("xsin").getIndex());
            assertEquals(3, error("sinx").getIndex());
            assertEquals("Expected '(' after sin but found 'x' at index 3 in \"sinx\"", error("sinx").getMessage());
            assertEquals(3, error("sinh(x)").getIndex());
        }

        @Test
        void sameOrderAsExplicitMultiplication() {
            assertEquals("(2.0 * (x ^ 2.0))", parsed("2x^2"));
            assertEquals("((1.0 / 2.0) * x)", parsed("1/2x"));
            assertEquals("((x ^ 2.0) * y)", parsed("x^2y"));
            assertEquals("((-2.0) * x)", parsed("-2x"));
            assertEquals("((2.0 * x) + (3.0 * y))", parsed("2x + 3y"));
            assertEquals("((e ^ 2.0) * x)", parsed("e^2x"));
        }

        @Test
        void minusAfterAnOperandSubtracts() {
            assertEquals("(x - y)", parsed("x -y"));
        }

        @Test
        void implicitProductsSpanBothOperands() {
            final String text = "1 + 2(x + 1)";
            final BinaryOperation sum = assertInstanceOf(BinaryOperation.class, ExpressionParser.parse(text));
            assertEquals("2(x + 1)", text.substring(sum.right().start(), sum.right().end()));
            assertEquals(new BinaryOperation(Operator.MULTIPLY, new VariableReference(new Variable("x"), 0, 1),
                    new VariableReference(new Variable("y"), 1, 2), 0, 2), ExpressionParser.parse("xy"));
        }
    }

    @Nested
    class Parentheses {

        @Test
        void parenthesesGroup() {
            assertEquals("((x + 1.0) * 2.0)", parsed("(x + 1) * 2"));
            assertEquals("(x - (y - z))", parsed("x - (y - z)"));
            assertEquals("((2.0 ^ 3.0) ^ 2.0)", parsed("(2^3)^2"));
            assertEquals("((-x) ^ 2.0)", parsed("(-x)^2"));
        }

        @Test
        void parenthesesAddNoNode() {
            assertEquals(new VariableReference(new Variable("x"), 0, 7), ExpressionParser.parse("(((x)))"));
        }

        @Test
        void groupedNodesOfEveryKindSpanTheirParentheses() {
            assertEquals(new NumberLiteral(2, 0, 3), ExpressionParser.parse("(2)"));
            assertEquals(new Constant(MathConstant.PI, 0, 4), ExpressionParser.parse("(pi)"));
            assertEquals(new Negation(new VariableReference(new Variable("x"), 2, 3), 0, 4),
                    ExpressionParser.parse("(-x)"));
            assertEquals(new FunctionCall(MathFunction.LN, new VariableReference(new Variable("x"), 4, 5), 0, 7),
                    ExpressionParser.parse("(ln(x))"));
            assertEquals(new BinaryOperation(Operator.ADD, new VariableReference(new Variable("x"), 1, 2),
                    new NumberLiteral(1, 3, 4), 0, 5), ExpressionParser.parse("(x+1)"));
        }

        @Test
        void missingClosingParenthesisThrows() {
            final ParseException e = error("(x + 1");
            assertEquals(6, e.getIndex());
            assertEquals("Expected ')' to match the '(' at index 0 but found the end of the expression "
                    + "at index 6 in \"(x + 1\"", e.getMessage());
        }

        @Test
        void extraClosingParenthesisThrows() {
            final ParseException e = error("(x + 1))");
            assertEquals(7, e.getIndex());
            assertEquals("Unexpected ')' at index 7 in \"(x + 1))\"", e.getMessage());
        }

        @Test
        void emptyParenthesesThrow() {
            final ParseException e = error("()");
            assertEquals(1, e.getIndex());
            assertEquals("Expected a number, a name or '(' but found ')' at index 1 in \"()\"", e.getMessage());
        }
    }

    @Nested
    class Functions {

        @ParameterizedTest
        @EnumSource(MathFunction.class)
        void eachFunction(final MathFunction function) {
            final String text = function.functionName() + "(x)";
            final Expression expected = new FunctionCall(function,
                    new VariableReference(new Variable("x"), text.length() - 2, text.length() - 1), 0, text.length());
            assertEquals(expected, ExpressionParser.parse(text));
        }

        @Test
        void argumentsAreWholeExpressions() {
            assertEquals("sin[(x * y)]", parsed("sin(x*y)"));
            assertEquals("((x ^ 2.0) + sin[(x * y)])", parsed("x^2 + sin(x*y)"));
            assertEquals("sqrt[ln[abs[(x - 1.0)]]]", parsed("sqrt(ln(abs(x - 1)))"));
        }

        @Test
        void functionsApplyBeforePowers() {
            assertEquals("(sin[x] ^ 2.0)", parsed("sin(x)^2"));
            assertEquals("(-cos[x])", parsed("-cos(x)"));
        }

        @Test
        void spacesBeforeTheParenthesis() {
            assertEquals(new FunctionCall(MathFunction.EXP, new NumberLiteral(1, 5, 6), 0, 7),
                    ExpressionParser.parse("exp (1)"));
        }

        @Test
        void functionWithoutParenthesesThrows() {
            final ParseException e = error("sin x");
            assertEquals(4, e.getIndex());
            assertEquals("Expected '(' after sin but found 'x' at index 4 in \"sin x\"", e.getMessage());
            assertEquals(3, error("cos").getIndex());
        }

        @Test
        void unclosedArgumentThrows() {
            assertEquals(6, error("sin(x ").getIndex());
            assertEquals(4, error("ln(x, y)").getIndex());
        }

        @Test
        void functionNamesAreCaseSensitive() {
            assertEquals("(((S * i) * n) * x)", parsed("Sin(x)"));
        }
    }

    @Nested
    class Spans {

        @Test
        void everyNodeRecordsItsText() {
            final String text = "  2*x^3 + sin( y ) ";
            final BinaryOperation sum = assertInstanceOf(BinaryOperation.class, ExpressionParser.parse(text));
            assertEquals("2*x^3 + sin( y )", text.substring(sum.start(), sum.end()));
            final BinaryOperation product = assertInstanceOf(BinaryOperation.class, sum.left());
            assertEquals("2*x^3", text.substring(product.start(), product.end()));
            assertEquals("x^3", text.substring(product.right().start(), product.right().end()));
            final FunctionCall call = assertInstanceOf(FunctionCall.class, sum.right());
            assertEquals("sin( y )", text.substring(call.start(), call.end()));
            assertEquals("y", text.substring(call.argument().start(), call.argument().end()));
        }

        @Test
        void groupedOperandsSpanTheirParentheses() {
            final String text = "(x + 1)*2 - (-8)^(1/3)";
            final BinaryOperation difference = assertInstanceOf(BinaryOperation.class, ExpressionParser.parse(text));
            assertEquals(text, text.substring(difference.start(), difference.end()));
            final BinaryOperation product = assertInstanceOf(BinaryOperation.class, difference.left());
            assertEquals("(x + 1)*2", text.substring(product.start(), product.end()));
            assertEquals(new BinaryOperation(Operator.ADD, new VariableReference(new Variable("x"), 1, 2),
                    new NumberLiteral(1, 5, 6), 0, 7), product.left());
            final BinaryOperation power = assertInstanceOf(BinaryOperation.class, difference.right());
            assertEquals("(-8)^(1/3)", text.substring(power.start(), power.end()));
            assertEquals("(-8)", text.substring(power.left().start(), power.left().end()));
            assertEquals("(1/3)", text.substring(power.right().start(), power.right().end()));
        }
    }

    @Nested
    class Text {

        @Test
        void nullThrows() {
            assertThrows(NullPointerException.class, () -> ExpressionParser.parse(null));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t\n "})
        void emptyTextThrows(final String text) {
            final ParseException e = error(text);
            assertEquals(0, e.getIndex());
            assertEquals(text, e.getInput());
            assertEquals("The expression is empty at index 0 in \"" + text + "\"", e.getMessage());
        }

        @ParameterizedTest
        @ValueSource(strings = {"x = 2", "x < 2", "x <= 2", "x > 2", "x >= 2"})
        void relationSignsThrow(final String text) {
            final ParseException e = error(text);
            assertEquals(2, e.getIndex());
            assertEquals("Unexpected '" + text.substring(2, text.lastIndexOf(' ')) + "' at index 2 in \"" + text + "\"",
                    e.getMessage());
        }

        @Test
        void whitespaceIsIgnored() {
            assertEquals("(x + (2.0 * y))", parsed("\tx\n+ 2 *  y  "));
            assertEquals("(x + (2.0 * y))", parsed("x+2*y"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"x # 2", "x , 2", "x ! 2", "x [ 2", "x é 2", "x Ω 2"})
        void unexpectedCharactersThrow(final String text) {
            final ParseException e = error(text);
            assertEquals(2, e.getIndex());
            assertEquals("Unexpected character '" + text.charAt(2) + "' at index 2 in \"" + text + "\"",
                    e.getMessage());
        }
    }

    @Nested
    class Nesting {

        @Test
        void nestingUpToTheLimit() {
            final int levels = ExpressionParser.MAX_NESTING - 1;
            final Expression parsed = ExpressionParser.parse("(".repeat(levels) + "x" + ")".repeat(levels));
            assertEquals(new VariableReference(new Variable("x"), 0, 2 * levels + 1), parsed);
        }

        @Test
        void tooManyParenthesesThrows() {
            final int levels = ExpressionParser.MAX_NESTING;
            final ParseException e = error("(".repeat(levels) + "x" + ")".repeat(levels));
            assertEquals(levels, e.getIndex());
        }

        @Test
        void tooManyFunctionCallsThrows() {
            final int levels = ExpressionParser.MAX_NESTING;
            assertEquals(4 * levels, error("sin(".repeat(levels) + "x" + ")".repeat(levels)).getIndex());
        }

        @Test
        void tooManySignsThrows() {
            final int levels = ExpressionParser.MAX_NESTING;
            assertEquals(levels, error("-".repeat(levels) + "x").getIndex());
        }

        @Test
        void tooManyPowersThrows() {
            final int levels = ExpressionParser.MAX_NESTING;
            final ParseException e = error("x" + "^x".repeat(levels));
            assertEquals(2 * levels, e.getIndex());
        }

        @Test
        void longSumsAndProductsAreNotNesting() {
            final int terms = 100_000;
            final Expression sum = ExpressionParser.parse("x" + "+x".repeat(terms - 1));
            assertEquals(new BinaryOperation(Operator.ADD,
                    ((BinaryOperation) sum).left(), new VariableReference(new Variable("x"), 2 * terms - 2, 2 * terms - 1),
                    0, 2 * terms - 1), sum);
        }
    }

    @Nested
    class LargeInputs {

        @Test
        @Timeout(5)
        void polynomialOfTenThousandTerms() {
            final StringBuilder text = new StringBuilder("1");
            for (int i = 1; i < 10_000; i++) {
                text.append(" + ").append(i + 1).append("*x^").append(i);
            }
            Expression node = ExpressionParser.parse(text.toString());
            int terms = 1;
            while (node instanceof BinaryOperation sum && sum.operator() == Operator.ADD) {
                terms++;
                node = sum.left();
            }
            assertEquals(10_000, terms);
            assertEquals(new NumberLiteral(1, 0, 1), node);
        }

        @Test
        @Timeout(5)
        void millionCharacterExpression() {
            final String text = "sin(x_1*y2) - 3.5/(z^2 + 1) + ".repeat(33_000) + "0";
            final Expression parsed = ExpressionParser.parse(text);
            assertEquals(0, parsed.start());
            assertEquals(text.length(), parsed.end());
        }

        @Test
        @Timeout(5)
        void hundredThousandLettersInARow() {
            final Expression product = ExpressionParser.parse("xy".repeat(50_000));
            assertEquals(new BinaryOperation(Operator.MULTIPLY, ((BinaryOperation) product).left(),
                    new VariableReference(new Variable("y"), 99_999, 100_000), 0, 100_000), product);
        }

        @Test
        @Timeout(5)
        void numberWithManyDigits() {
            final Expression parsed = ExpressionParser.parse("0." + "3".repeat(100_000));
            assertEquals(new NumberLiteral(1.0 / 3, 0, 100_002), parsed);
        }

        @Test
        @Timeout(5)
        void errorAtTheEndOfALongExpression() {
            final String text = "x + ".repeat(250_000);
            assertEquals(text.length(), error(text).getIndex());
        }
    }
}
