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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpressionTests {

    private static final Expression X = new VariableReference(new Variable("x"), 0, 1);

    @Nested
    class Nodes {

        @Test
        void numberLiteral() {
            final NumberLiteral number = new NumberLiteral(2.5, 3, 6);
            assertEquals(2.5, number.value());
            assertEquals(3, number.start());
            assertEquals(6, number.end());
            assertEquals(new NumberLiteral(0, 0, 1), new NumberLiteral(0, 0, 1));
        }

        @ParameterizedTest
        @ValueSource(doubles = {-1, -0.0001, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
        void numberLiteralMustBeFiniteAndNotNegative(final double value) {
            assertThrows(IllegalArgumentException.class, () -> new NumberLiteral(value, 0, 1));
        }

        @Test
        void constant() {
            final Constant pi = new Constant(MathConstant.PI, 0, 2);
            assertEquals(MathConstant.PI, pi.constant());
            assertThrows(NullPointerException.class, () -> new Constant(null, 0, 2));
        }

        @Test
        void variableReference() {
            assertEquals(new Variable("x"), ((VariableReference) X).variable());
            assertThrows(NullPointerException.class, () -> new VariableReference(null, 0, 1));
        }

        @Test
        void negation() {
            assertSame(X, new Negation(X, 0, 2).operand());
            assertThrows(NullPointerException.class, () -> new Negation(null, 0, 2));
        }

        @Test
        void binaryOperation() {
            final BinaryOperation sum = new BinaryOperation(Operator.ADD, X, new NumberLiteral(1, 4, 5), 0, 5);
            assertEquals(Operator.ADD, sum.operator());
            assertSame(X, sum.left());
            assertEquals(new NumberLiteral(1, 4, 5), sum.right());
            assertThrows(NullPointerException.class, () -> new BinaryOperation(null, X, X, 0, 5));
            assertThrows(NullPointerException.class, () -> new BinaryOperation(Operator.ADD, null, X, 0, 5));
            assertThrows(NullPointerException.class, () -> new BinaryOperation(Operator.ADD, X, null, 0, 5));
        }

        @Test
        void functionCall() {
            final FunctionCall call = new FunctionCall(MathFunction.SIN, X, 0, 6);
            assertEquals(MathFunction.SIN, call.function());
            assertSame(X, call.argument());
            assertThrows(NullPointerException.class, () -> new FunctionCall(null, X, 0, 6));
            assertThrows(NullPointerException.class, () -> new FunctionCall(MathFunction.SIN, null, 0, 6));
        }

        @Test
        void nodesFromDifferentPlacesAreNotEqual() {
            assertNotEquals(new NumberLiteral(1, 0, 1), new NumberLiteral(1, 2, 3));
        }
    }

    @Nested
    class Spans {

        @Test
        void negativeStartThrows() {
            assertThrows(IllegalArgumentException.class, () -> new NumberLiteral(1, -1, 1));
        }

        @Test
        void emptySpanThrows() {
            assertThrows(IllegalArgumentException.class, () -> new Constant(MathConstant.E, 2, 2));
        }

        @Test
        void endBeforeStartThrows() {
            assertThrows(IllegalArgumentException.class, () -> new VariableReference(new Variable("x"), 3, 2));
            assertThrows(IllegalArgumentException.class, () -> new Negation(X, 3, 2));
            assertThrows(IllegalArgumentException.class, () -> new BinaryOperation(Operator.ADD, X, X, 3, 2));
            assertThrows(IllegalArgumentException.class, () -> new FunctionCall(MathFunction.LN, X, 3, 2));
        }
    }

    @Nested
    class Names {

        @Test
        void operatorSymbols() {
            assertEquals("+", Operator.ADD.symbol());
            assertEquals("-", Operator.SUBTRACT.symbol());
            assertEquals("*", Operator.MULTIPLY.symbol());
            assertEquals("/", Operator.DIVIDE.symbol());
            assertEquals("^", Operator.POWER.symbol());
        }

        @Test
        void functionsByName() {
            for (final MathFunction function : MathFunction.values()) {
                assertEquals(Optional.of(function), MathFunction.fromName(function.functionName()));
            }
            assertEquals("arctan", MathFunction.ARCTAN.functionName());
            assertEquals(Optional.empty(), MathFunction.fromName("SIN"));
            assertEquals(Optional.empty(), MathFunction.fromName("x"));
        }

        @Test
        void constantsByName() {
            assertEquals(Optional.of(MathConstant.PI), MathConstant.fromName("pi"));
            assertEquals(Optional.of(MathConstant.E), MathConstant.fromName("e"));
            assertEquals(Optional.empty(), MathConstant.fromName("Pi"));
            assertEquals(Optional.of(MathConstant.PI), MathConstant.fromName("\u03c0"));
            assertEquals(Math.PI, MathConstant.PI.value());
            assertEquals(Math.E, MathConstant.E.value());
        }
    }

    @Nested
    class ParseExceptions {

        @Test
        void messageInputAndIndex() {
            final ParseException e = new ParseException("Unexpected ')'", "x)", 1);
            assertEquals("Unexpected ')' at index 1 in \"x)\"", e.getMessage());
            assertEquals("x)", e.getInput());
            assertEquals(1, e.getIndex());
        }

        @Test
        void indexMayBeTheInputLength() {
            assertEquals(2, new ParseException("Expected ')'", "(x", 2).getIndex());
        }

        @Test
        void invalidArgumentsThrow() {
            assertThrows(NullPointerException.class, () -> new ParseException(null, "x", 0));
            assertThrows(NullPointerException.class, () -> new ParseException("problem", null, 0));
            assertThrows(IndexOutOfBoundsException.class, () -> new ParseException("problem", "x", -1));
            assertThrows(IndexOutOfBoundsException.class, () -> new ParseException("problem", "x", 2));
        }

        @Test
        void isAnIllegalArgumentException() {
            assertThrows(IllegalArgumentException.class, () -> ExpressionParser.parse(")"));
        }
    }
}
