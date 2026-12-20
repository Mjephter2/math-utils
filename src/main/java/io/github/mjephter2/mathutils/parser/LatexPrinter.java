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
import java.util.Set;

/**
 * Writes a syntax tree as LaTeX, the typesetting language most math sites render, such as
 * {@code "2x^{2} + \sin\left(x\right)"}.
 *
 * <p>Division is written as a fraction, {@code \frac{a}{b}}, and a power puts its exponent in
 * braces, {@code x^{n}}. A number times a variable, a constant, a function or a power of a
 * variable or constant is written side by side, as in {@code 2x} or {@code 3\pi}; every other
 * product uses {@code \cdot}. Parentheses, written as {@code \left( \right)}, appear only where
 * the tree needs them, the same places {@link ExpressionPrinter} puts them, except around a
 * fraction, which never needs them inside a sum or a product.
 *
 * <p>Numbers are written in full, without an exponent or a trailing .0, and {@code pi} is
 * written {@code \pi}. A variable keeps its name; a name of several letters is set in italics
 * as one word ({@code \mathit{speed}}), a Greek letter's name becomes that letter
 * ({@code theta} is {@code \theta}), and trailing digits or a part after an underscore become a
 * subscript ({@code x1} and {@code x_1} are both {@code x_{1}}).
 */
public final class LatexPrinter {

    private static final int SUM = 1;
    private static final int PRODUCT = 2;
    private static final int NEGATION = 3;
    private static final int POWER = 4;
    private static final int ATOM = 5;

    private static final Set<String> GREEK = Set.of("alpha", "beta", "gamma", "delta", "epsilon",
            "zeta", "eta", "theta", "iota", "kappa", "lambda", "mu", "nu", "xi", "rho", "sigma", "tau",
            "upsilon", "phi", "chi", "psi", "omega", "Gamma", "Delta", "Theta", "Lambda", "Xi", "Sigma",
            "Upsilon", "Phi", "Psi", "Omega");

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

    /**
     * {@return a number written as LaTeX: in full, without an exponent or a trailing .0, such as
     * {@code "2"}, {@code "0.5"} or {@code "-3"}}
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static String number(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Only a finite number can be written: " + value);
        }
        return value == 0 ? "0" : BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /**
     * {@return a variable's name written as LaTeX, as the class description sets out}
     * @param name the name; never null or empty
     * @throws IllegalArgumentException when the name is null or empty
     */
    public static String variable(final String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("A variable needs a name");
        }
        final int underscore = name.indexOf('_');
        int split = underscore >= 0 ? underscore : name.length();
        if (underscore < 0) {
            while (split > 1 && Character.isDigit(name.charAt(split - 1))) {
                split--;
            }
        }
        final String base = name.substring(0, split);
        final String subscript = name.substring(Math.min(name.length(), underscore >= 0 ? split + 1 : split));
        final String written;
        if (GREEK.contains(base)) {
            written = "\\" + base;
        } else if (base.length() == 1) {
            written = base;
        } else {
            written = "\\mathit{" + base + "}";
        }
        return subscript.isEmpty() ? written : written + "_{" + subscript.replace("_", "\\_") + "}";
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
            pieces.push(number(number.value()));
        } else if (node instanceof Constant constant) {
            pieces.push(constant.constant() == MathConstant.PI ? "\\pi" : "e");
        } else if (node instanceof VariableReference variable) {
            pieces.push(variable(variable.variable().getName()));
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

    /** Whether a product of these two is written with no sign between them, as in 2x. */
    private static boolean sideBySide(final Expression left, final Expression right) {
        if (!(left instanceof NumberLiteral) || right instanceof FunctionCall) {
            return left instanceof NumberLiteral;
        }
        final Expression base = right instanceof BinaryOperation power && power.operator() == Operator.POWER
                ? power.left() : right;
        return base instanceof VariableReference || base instanceof Constant;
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
