package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Writes a syntax tree as text, with only the parentheses its structure needs, such as
 * {@code "x^2 + sin(x*y)"}. Reading the text back with {@link ExpressionParser} gives a tree of
 * the same shape (its nodes read from new places in the new text).
 *
 * <p>The text has a space on each side of + and - and none around * / ^; multiplication is
 * always written with *. Numbers are written in full, without an exponent, and without a
 * trailing .0, such as 2, 0.5 or 0.00001. A negation that is the right operand of an operator is
 * put in parentheses, as in x + (-y) or 2^(-1), and so is the base of a power that is not a
 * number, constant, variable or function call, as in (-x)^2 or (x + 1)^2.
 */
public final class ExpressionPrinter {

    /** How tightly each kind of node binds, from loosest to tightest. */
    private static final int SUM = 1;
    private static final int PRODUCT = 2;
    private static final int NEGATION = 3;
    private static final int POWER = 4;
    private static final int ATOM = 5;

    private ExpressionPrinter() {
    }

    /**
     * {@return the tree written as text}
     * @param expression the expression to print
     * @throws NullPointerException when the tree is null
     */
    public static String print(final Expression expression) {
        Objects.requireNonNull(expression, "expression");
        final StringBuilder text = new StringBuilder();
        // pieces still to write, last first: text, or a node to expand
        final Deque<Object> pieces = new ArrayDeque<>();
        pieces.push(expression);
        while (!pieces.isEmpty()) {
            final Object piece = pieces.pop();
            if (piece instanceof String string) {
                text.append(string);
            } else {
                expand((Expression) piece, pieces);
            }
        }
        return text.toString();
    }

    /**
     * {@return the relation written as text, such as {@code "x^2 = 4"}: each side as {@link #print(Expression)}
     * writes it, with the sign between them}
     * @param relation the relation to print
     * @throws NullPointerException when the relation is null
     */
    public static String print(final Relation relation) {
        Objects.requireNonNull(relation, "relation");
        return print(relation.left()) + " " + relation.operator().symbol() + " " + print(relation.right());
    }

    /** Pushes the pieces of a node, last first. */
    private static void expand(final Expression node, final Deque<Object> pieces) {
        if (node instanceof NumberLiteral number) {
            pieces.push(BigDecimal.valueOf(number.value()).stripTrailingZeros().toPlainString());
        } else if (node instanceof Constant constant) {
            pieces.push(constant.constant().constantName());
        } else if (node instanceof VariableReference variable) {
            pieces.push(variable.variable().getName());
        } else if (node instanceof FunctionCall call) {
            pieces.push(")");
            pieces.push(call.argument());
            pieces.push(call.function().functionName() + "(");
        } else if (node instanceof Negation negation) {
            operand(negation.operand(), level(negation.operand()) < NEGATION, pieces);
            pieces.push("-");
        } else {
            final BinaryOperation operation = (BinaryOperation) node;
            final int level = level(operation);
            final String symbol = operation.operator().symbol();
            // ExpressionParser reads the right operand of + and - as a product and that of
            // * / ^ as a signed operand, so looser right operands need parentheses; the base of
            // a power must be a number, constant, variable or function call
            operand(operation.right(), operation.right() instanceof Negation
                    || level(operation.right()) <= Math.min(level, PRODUCT), pieces);
            pieces.push(level == SUM ? " " + symbol + " " : symbol);
            operand(operation.left(), level(operation.left()) < (level == POWER ? ATOM : level), pieces);
        }
    }

    private static void operand(final Expression operand, final boolean parenthesized, final Deque<Object> pieces) {
        if (parenthesized) {
            pieces.push(")");
            pieces.push(operand);
            pieces.push("(");
        } else {
            pieces.push(operand);
        }
    }

    private static int level(final Expression node) {
        if (node instanceof Negation) {
            return NEGATION;
        }
        if (node instanceof BinaryOperation operation) {
            return switch (operation.operator()) {
                case ADD, SUBTRACT -> SUM;
                case MULTIPLY, DIVIDE -> PRODUCT;
                case POWER -> POWER;
            };
        }
        return ATOM;
    }
}
