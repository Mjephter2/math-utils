package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;

import java.util.Objects;

/**
 * A node of the syntax tree read from text by {@link ExpressionParser}, such as the sum in
 * x + 1. Every node records the part of the text it was read from, from {@link #start()}
 * (included) to {@link #end()} (excluded), so the text of a node is
 * {@code text.substring(node.start(), node.end())}, including the parentheses around it, if
 * any.
 *
 * <p>Nodes are immutable. Two nodes are equal when they have the same parts read from the same
 * places in the text.
 */
public sealed interface Expression {

    /**
     * The index in the text where the node starts, counting from 0.
     */
    int start();

    /**
     * The index in the text just after the node ends.
     */
    int end();

    /**
     * A number written with digits, such as 2 or 0.5.
     * @param value - the number, finite and not negative
     */
    record NumberLiteral(double value, int start, int end) implements Expression {
        /**
         * @throws IllegalArgumentException when the value is negative, NaN (not a number) or
         * infinite, or the place in the text is not valid
         */
        public NumberLiteral {
            if (!Double.isFinite(value) || value < 0) {
                throw new IllegalArgumentException("A number must be finite and not negative, not " + value);
            }
            checkSpan(start, end);
        }
    }

    /**
     * A constant written by name, such as pi.
     */
    record Constant(MathConstant constant, int start, int end) implements Expression {
        /**
         * @throws NullPointerException when the constant is null
         * @throws IllegalArgumentException when the place in the text is not valid
         */
        public Constant {
            Objects.requireNonNull(constant, "constant");
            checkSpan(start, end);
        }
    }

    /**
     * A variable, such as x.
     */
    record VariableReference(Variable variable, int start, int end) implements Expression {
        /**
         * @throws NullPointerException when the variable is null
         * @throws IllegalArgumentException when the place in the text is not valid
         */
        public VariableReference {
            Objects.requireNonNull(variable, "variable");
            checkSpan(start, end);
        }
    }

    /**
     * The negative of an expression, such as -x.
     */
    record Negation(Expression operand, int start, int end) implements Expression {
        /**
         * @throws NullPointerException when the operand is null
         * @throws IllegalArgumentException when the place in the text is not valid
         */
        public Negation {
            Objects.requireNonNull(operand, "operand");
            checkSpan(start, end);
        }
    }

    /**
     * Two expressions joined by an operator, such as x + 1.
     */
    record BinaryOperation(Operator operator, Expression left, Expression right, int start, int end)
            implements Expression {
        /**
         * @throws NullPointerException when the operator or an operand is null
         * @throws IllegalArgumentException when the place in the text is not valid
         */
        public BinaryOperation {
            Objects.requireNonNull(operator, "operator");
            Objects.requireNonNull(left, "left");
            Objects.requireNonNull(right, "right");
            checkSpan(start, end);
        }
    }

    /**
     * A function applied to an argument, such as sin(x).
     */
    record FunctionCall(MathFunction function, Expression argument, int start, int end) implements Expression {
        /**
         * @throws NullPointerException when the function or the argument is null
         * @throws IllegalArgumentException when the place in the text is not valid
         */
        public FunctionCall {
            Objects.requireNonNull(function, "function");
            Objects.requireNonNull(argument, "argument");
            checkSpan(start, end);
        }
    }

    private static void checkSpan(final int start, final int end) {
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("A node must start at 0 or later and end after it starts, not "
                    + start + " to " + end);
        }
    }
}
