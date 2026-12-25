package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Writes a syntax tree as LaTeX, the typesetting language most math sites render, such as
 * {@code "2x^{2} + \sin\left(x\right)"}.
 *
 * <p>Division is written as a fraction, {@code \frac{a}{b}}, and a power puts its exponent in
 * braces, {@code x^{n}}. A number (or a negated number) times a variable, a constant, a function or a power of a
 * variable or constant is written side by side, as in {@code 2x} or {@code 3\pi}, and so is a
 * variable or a power of one after another, as in {@code 2xy} or {@code x^{2}y}; every other
 * product uses {@code \cdot}. Parentheses, written as {@code \left( \right)}, appear only where
 * the tree needs them, the same places {@link ExpressionPrinter} puts them, except around a
 * fraction, which never needs them inside a sum or a product.
 *
 * <p>Numbers and variable names are written by {@link Latex}, and {@code pi} is written
 * {@code \pi}.
 */
public final class LatexPrinter {

    private static final int SUM = 1;
    private static final int PRODUCT = 2;
    private static final int NEGATION = 3;
    private static final int POWER = 4;
    private static final int ATOM = 5;

    private LatexPrinter() {
    }

    /**
     * {@return the tree written as LaTeX}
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
     * {@return the relation written as LaTeX, such as {@code "x^{2} \le 4"}: each side as
     * {@link #print(Expression)} writes it, with the sign between them}
     * @param relation the relation to print
     * @throws NullPointerException when the relation is null
     */
    public static String print(final Relation relation) {
        Objects.requireNonNull(relation, "relation");
        return print(relation.left()) + " " + symbol(relation.operator()) + " " + print(relation.right());
    }

    private static String symbol(final RelationOperator operator) {
        return switch (operator) {
            case EQUAL_TO -> "=";
            case LESS_THAN -> "<";
            case LESS_THAN_OR_EQUAL_TO -> "\\le";
            case GREATER_THAN -> ">";
            case GREATER_THAN_OR_EQUAL_TO -> "\\ge";
        };
    }

    /** Pushes the pieces of a node, last first. */
    private static void expand(final Expression node, final Deque<Object> pieces) {
        if (node instanceof NumberLiteral number) {
            pieces.push(Latex.number(number.value()));
        } else if (node instanceof Constant constant) {
            pieces.push(constant.constant() == MathConstant.PI ? "\\pi" : "e");
        } else if (node instanceof VariableReference variable) {
            pieces.push(Latex.variable(variable.variable().getName()));
        } else if (node instanceof FunctionCall call) {
            function(call, pieces);
        } else if (node instanceof Negation negation) {
            final Expression operand = negation.operand();
            operand(operand, level(operand) <= NEGATION, pieces);
            pieces.push("-");
        } else {
            binary((BinaryOperation) node, pieces);
        }
    }

    private static void function(final FunctionCall call, final Deque<Object> pieces) {
        switch (call.function()) {
            case SQRT -> {
                pieces.push("}");
                pieces.push(call.argument());
                pieces.push("\\sqrt{");
            }
            case ABS -> {
                pieces.push("\\right|");
                pieces.push(call.argument());
                pieces.push("\\left|");
            }
            case FLOOR -> {
                pieces.push("\\right\\rfloor");
                pieces.push(call.argument());
                pieces.push("\\left\\lfloor ");
            }
            case CEIL -> {
                pieces.push("\\right\\rceil");
                pieces.push(call.argument());
                pieces.push("\\left\\lceil ");
            }
            default -> {
                pieces.push("\\right)");
                pieces.push(call.argument());
                pieces.push("\\" + call.function().functionName() + "\\left(");
            }
        }
    }

    private static void binary(final BinaryOperation operation, final Deque<Object> pieces) {
        final Expression left = operation.left();
        final Expression right = operation.right();
        switch (operation.operator()) {
            case DIVIDE -> {
                pieces.push("}");
                pieces.push(right);
                pieces.push("}{");
                pieces.push(left);
                pieces.push("\\frac{");
            }
            case POWER -> {
                pieces.push("}");
                pieces.push(right);
                pieces.push("^{");
                // a base that is not a number, constant, variable or function call needs parentheses
                operand(left, left instanceof Negation || left instanceof BinaryOperation, pieces);
            }
            default -> {
                final int level = level(operation);
                operand(right, level(right) == NEGATION || level(right) <= Math.min(level, PRODUCT), pieces);
                if (level == SUM) {
                    pieces.push(operation.operator() == Operator.ADD ? " + " : " - ");
                } else {
                    pieces.push(sideBySide(left, right) ? "" : " \\cdot ");
                }
                operand(left, level(left) < level, pieces);
            }
        }
    }

    /** Whether a product of these two is written with no sign between them, as in 2x, -2x or 2xy. */
    private static boolean sideBySide(final Expression product, final Expression right) {
        if (isVariablePower(right) && isVariablePower(lastFactor(product))) {
            return true;
        }
        final Expression left = product instanceof Negation negation && negation.operand() instanceof NumberLiteral
                ? negation.operand() : product;
        if (!(left instanceof NumberLiteral) || right instanceof FunctionCall) {
            return left instanceof NumberLiteral;
        }
        final Expression base = right instanceof BinaryOperation power && power.operator() == Operator.POWER
                ? power.left() : right;
        return base instanceof VariableReference || base instanceof Constant;
    }

    /** {@return the last factor of a product, such as y in 2 * x * y or in -y, or the expression itself} */
    private static Expression lastFactor(final Expression expression) {
        if (expression instanceof Negation negation) {
            return lastFactor(negation.operand());
        }
        return expression instanceof BinaryOperation product && product.operator() == Operator.MULTIPLY
                ? product.right() : expression;
    }

    /** {@return whether the expression is a variable or a power of a variable, such as y or x^2} */
    private static boolean isVariablePower(final Expression expression) {
        final Expression base = expression instanceof BinaryOperation power && power.operator() == Operator.POWER
                ? power.left() : expression;
        return base instanceof VariableReference;
    }

    private static void operand(final Expression operand, final boolean parenthesized, final Deque<Object> pieces) {
        if (parenthesized) {
            pieces.push("\\right)");
            pieces.push(operand);
            pieces.push("\\left(");
        } else {
            pieces.push(operand);
        }
    }

    /** How tightly a node binds; a fraction binds like an atom, since its bar groups it. */
    private static int level(final Expression node) {
        if (node instanceof Negation) {
            return NEGATION;
        }
        if (node instanceof BinaryOperation operation) {
            return switch (operation.operator()) {
                case ADD, SUBTRACT -> SUM;
                case MULTIPLY -> PRODUCT;
                case DIVIDE -> ATOM;
                case POWER -> POWER;
            };
        }
        return ATOM;
    }
}
