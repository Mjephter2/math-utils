package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Reads text such as {@code "x^2 + sin(x*y)"} into a syntax tree ({@link Expression}).
 *
 * <p>The text may contain:
 * <ul>
 *   <li>numbers written with digits and an optional decimal point, such as 2, 0.5 or .5;</li>
 *   <li>variables: one letter, optionally followed by digits and by a subscript made of
 *   {@code _} and letters or digits, such as x, y2 or x_1. Letters are case sensitive, and the
 *   lowercase Greek letters &alpha; to &omega; are letters too. θ can also be spelled {@code theta},
 *   which is the one variable θ, not t times h times e times t times a;</li>
 *   <li>several letters in a row, which are read from the left as the longest function or
 *   constant name, otherwise as a one-letter variable: xy is x times y, xsin(y) is x times
 *   sin(y), pix is pi times x, and exp(x) is the function exp. Digits and a subscript belong to
 *   the last letter, so xy2 is x times y2;</li>
 *   <li>the constants {@code pi} (also written π) and {@code e} ({@link MathConstant});</li>
 *   <li>the functions of {@link MathFunction}, such as {@code sin}, each followed by its argument
 *   in parentheses: {@code sin(x)};</li>
 *   <li>the operators {@code + - * / ^}, parentheses, and spaces, tabs or line breaks between
 *   any of these.</li>
 * </ul>
 * Two operands side by side are multiplied, as in 2x, 3sin(x), 2(x + 1) or (x + 1)(x - 1),
 * except that a number cannot follow another operand: write 2x, not x2 (a variable) or x 2.
 * From first to last, ^ applies first, then a leading - or +, then * and / and multiplication
 * by writing side by side, then + and -. So 2x^2 is 2(x²), 1/2x is (1/2)x, -x^2 is -(x²),
 * and 2^-1 is 2⁻¹. The operators * / + - are read from left to right, so
 * 8/4/2 is (8/4)/2, and ^ from right to left, so 2^3^2 is 2^(3²).
 *
 * <p>A leading + leaves its operand unchanged, and parentheses only group: neither adds a node
 * to the tree. A node read from inside parentheses records the parentheses as part of its text,
 * so the text of (x + 1)*2 is all of "(x + 1)*2" and the text of its left operand is "(x + 1)".
 * Expressions may be nested at most {@value #MAX_NESTING} levels deep, counting each
 * parenthesis, function call, leading sign and power.
 */
public final class ExpressionParser {

    /** The first and last lowercase Greek letters, α and ω, which can be variables too. */
    private static final char GREEK_ALPHA = '\u03b1';
    private static final char GREEK_OMEGA = '\u03c9';

    /** The letter θ, and the name it can be spelled with. */
    private static final String THETA = "\u03b8";
    private static final String THETA_NAME = "theta";

    /** The most levels an expression can be nested, see the class description. */
    public static final int MAX_NESTING = 250;

    private final String input;
    private final List<Token> tokens;
    private int position;
    private int nesting;

    private ExpressionParser(final String input) {
        this.input = input;
        this.tokens = new Tokenizer(input).tokenize();
    }

    /**
     * {@return the syntax tree of the given text}
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not a valid expression
     */
    public static Expression parse(final String text) {
        Objects.requireNonNull(text, "text");
        if (text.isBlank()) {
            throw new ParseException("The expression is empty", text, 0);
        }
        return new ExpressionParser(text).parseAll();
    }

    /**
     * {@return the two sides and the sign of an equation or inequality, such as x^2 = 4 or 2x + 1 &lt; 5}
     * The sign is one of {@link RelationOperator}, and each side is an expression as described
     * above.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two valid expressions with one sign between
     * them
     */
    public static Relation parseRelation(final String text) {
        Objects.requireNonNull(text, "text");
        if (text.isBlank()) {
            throw new ParseException("The equation is empty", text, 0);
        }
        return new ExpressionParser(text).parseRelation();
    }

    private Expression parseAll() {
        final Expression expression = sum();
        expectEnd();
        return expression;
    }

    private Relation parseRelation() {
        final Expression left = sum();
        final Token sign = expect(TokenType.RELATION, "'=', '<', '<=', '>' or '>='");
        final Expression right = sum();
        expectEnd();
        return new Relation(left, RelationOperator.fromSymbol(sign.text()).orElseThrow(), sign.start(), right);
    }

    private void expectEnd() {
        final Token next = peek();
        if (next.type() != TokenType.END) {
            throw new ParseException("Unexpected " + describe(next), input, next.start());
        }
    }

    /** {@return the next token, which must be of the given type} */
    private Token expect(final TokenType type, final String expected) {
        final Token next = next();
        if (next.type() != type) {
            throw new ParseException("Expected " + expected + " but found " + describe(next), input, next.start());
        }
        return next;
    }

    /** sum := product (('+' | '-') product)* */
    private Expression sum() {
        Expression left = product();
        while (peek().type() == TokenType.PLUS || peek().type() == TokenType.MINUS) {
            final Operator operator = next().type() == TokenType.PLUS ? Operator.ADD : Operator.SUBTRACT;
            final Expression right = product();
            left = new BinaryOperation(operator, left, right, left.start(), right.end());
        }
        return left;
    }

    /** product := signed (('*' | '/') signed | power)*, where a power right after an operand multiplies it */
    private Expression product() {
        Expression left = signed();
        while (true) {
            final TokenType type = peek().type();
            final Operator operator;
            if (type == TokenType.STAR || type == TokenType.SLASH) {
                next();
                operator = type == TokenType.STAR ? Operator.MULTIPLY : Operator.DIVIDE;
            } else if (type == TokenType.NAME || type == TokenType.LEFT_PARENTHESIS) {
                operator = Operator.MULTIPLY;
            } else {
                return left;
            }
            final Expression right = signed();
            left = new BinaryOperation(operator, left, right, left.start(), right.end());
        }
    }

    /** signed := ('-' | '+') signed | power */
    private Expression signed() {
        enter();
        final Expression result;
        final Token token = peek();
        if (token.type() == TokenType.MINUS) {
            next();
            final Expression operand = signed();
            result = new Negation(operand, token.start(), operand.end());
        } else if (token.type() == TokenType.PLUS) {
            next();
            result = signed();
        } else {
            result = power();
        }
        nesting--;
        return result;
    }

    /** power := primary ('^' signed)? */
    private Expression power() {
        final Expression base = primary();
        if (peek().type() != TokenType.CARET) {
            return base;
        }
        next();
        final Expression exponent = signed();
        return new BinaryOperation(Operator.POWER, base, exponent, base.start(), exponent.end());
    }

    /** primary := number | constant | variable | function '(' sum ')' | '(' sum ')' */
    private Expression primary() {
        final Token token = next();
        switch (token.type()) {
            case NUMBER:
                return number(token);
            case NAME:
                return name(token);
            case LEFT_PARENTHESIS:
                final Expression inner = sum();
                final Token close = closeParenthesis(token);
                return withSpan(inner, token.start(), close.end());
            default:
                throw new ParseException("Expected a number, a name or '(' but found " + describe(token),
                        input, token.start());
        }
    }

    private Expression number(final Token token) {
        final double value = Double.parseDouble(token.text());
        if (Double.isInfinite(value)) {
            throw new ParseException("The number " + token.text() + " is too large", input, token.start());
        }
        return new NumberLiteral(value, token.start(), token.end());
    }

    private Expression name(final Token token) {
        final String name = token.text();
        final Optional<MathFunction> function = MathFunction.fromName(name);
        if (function.isPresent()) {
            final Token open = next();
            if (open.type() != TokenType.LEFT_PARENTHESIS) {
                throw new ParseException("Expected '(' after " + name + " but found " + describe(open),
                        input, open.start());
            }
            final Expression argument = sum();
            final Token close = closeParenthesis(open);
            return new FunctionCall(function.get(), argument, token.start(), close.end());
        }
        final Optional<MathConstant> constant = MathConstant.fromName(name);
        if (constant.isPresent()) {
            return new Constant(constant.get(), token.start(), token.end());
        }
        if (name.startsWith(THETA_NAME)) {
            // theta, theta2 and theta_1 are the variables θ, θ2 and θ_1.
            return new VariableReference(new Variable(THETA + name.substring(THETA_NAME.length())), token.start(),
                    token.end());
        }
        if (isVariableName(name)) {
            return new VariableReference(new Variable(name), token.start(), token.end());
        }
        throw new ParseException("Unknown name '" + name + "'; only a one-letter variable can be followed "
                + "by digits or a subscript, such as x2 or x_1", input, token.start());
    }

    /** {@return the same node read from a wider part of the text, such as x + 1 read from (x + 1)} */
    private static Expression withSpan(final Expression node, final int start, final int end) {
        if (node instanceof NumberLiteral number) {
            return new NumberLiteral(number.value(), start, end);
        }
        if (node instanceof Constant constant) {
            return new Constant(constant.constant(), start, end);
        }
        if (node instanceof VariableReference variable) {
            return new VariableReference(variable.variable(), start, end);
        }
        if (node instanceof Negation negation) {
            return new Negation(negation.operand(), start, end);
        }
        if (node instanceof FunctionCall call) {
            return new FunctionCall(call.function(), call.argument(), start, end);
        }
        final BinaryOperation operation = (BinaryOperation) node;
        return new BinaryOperation(operation.operator(), operation.left(), operation.right(), start, end);
    }

    private static boolean isVariableName(final String name) {
        return name.length() == 1 || !Character.isLetter(name.charAt(1));
    }

    private Token closeParenthesis(final Token open) {
        final Token close = next();
        if (close.type() != TokenType.RIGHT_PARENTHESIS) {
            throw new ParseException("Expected ')' to match the '(' at index " + open.start()
                    + " but found " + describe(close), input, close.start());
        }
        return close;
    }

    private void enter() {
        if (++nesting > MAX_NESTING) {
            throw new ParseException("The expression is nested more than " + MAX_NESTING + " levels deep",
                    input, peek().start());
        }
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token next() {
        final Token token = tokens.get(position);
        if (token.type() != TokenType.END) {
            position++;
        }
        return token;
    }

    private static String describe(final Token token) {
        return token.type() == TokenType.END ? "the end of the expression" : "'" + token.text() + "'";
    }

    private enum TokenType {
        NUMBER, NAME, PLUS, MINUS, STAR, SLASH, CARET, LEFT_PARENTHESIS, RIGHT_PARENTHESIS, RELATION, END
    }

    private record Token(TokenType type, String text, int start, int end) {
    }

    /** Splits the text into tokens, ending with an END token at the text's length. */
    private static final class Tokenizer {

        private final String input;
        private int index;

        Tokenizer(final String input) {
            this.input = input;
        }

        List<Token> tokenize() {
            final List<Token> tokens = new ArrayList<>();
            while (true) {
                while (index < input.length() && Character.isWhitespace(input.charAt(index))) {
                    index++;
                }
                if (index == input.length()) {
                    tokens.add(new Token(TokenType.END, "", index, index));
                    return tokens;
                }
                token(tokens);
            }
        }

        private void token(final List<Token> tokens) {
            final char c = input.charAt(index);
            if (isDigit(c) || c == '.') {
                tokens.add(number());
                return;
            }
            if (isLetter(c)) {
                names(tokens);
                return;
            }
            if (c == '=' || c == '<' || c == '>') {
                final int start = index++;
                if (c != '=' && index < input.length() && input.charAt(index) == '=') {
                    index++;
                }
                tokens.add(new Token(TokenType.RELATION, input.substring(start, index), start, index));
                return;
            }
            final TokenType type = switch (c) {
                case '+' -> TokenType.PLUS;
                case '-' -> TokenType.MINUS;
                case '*' -> TokenType.STAR;
                case '/' -> TokenType.SLASH;
                case '^' -> TokenType.CARET;
                case '(' -> TokenType.LEFT_PARENTHESIS;
                case ')' -> TokenType.RIGHT_PARENTHESIS;
                default -> throw new ParseException("Unexpected character '" + c + "'", input, index);
            };
            tokens.add(new Token(type, String.valueOf(c), index, ++index));
        }

        /** digits ['.' digits], with at least one digit */
        private Token number() {
            final int start = index;
            skipDigits();
            if (index < input.length() && input.charAt(index) == '.') {
                index++;
                skipDigits();
            }
            final String text = input.substring(start, index);
            if (text.equals(".")) {
                throw new ParseException("Expected a digit before or after '.'", input, start);
            }
            return new Token(TokenType.NUMBER, text, start, index);
        }

        /**
         * letters digits* ['_' (letters | digits)+], split into names: from the left, the longest
         * function or constant name, otherwise a single letter. The digits and subscript belong
         * to the last name.
         */
        private void names(final List<Token> tokens) {
            final int start = index;
            while (index < input.length() && isLetter(input.charAt(index))) {
                index++;
            }
            final int lettersEnd = index;
            skipDigits();
            if (index < input.length() && input.charAt(index) == '_') {
                final int subscript = ++index;
                while (index < input.length() && (isLetter(input.charAt(index)) || isDigit(input.charAt(index)))) {
                    index++;
                }
                if (index == subscript) {
                    throw new ParseException("Expected letters or digits after '_'", input, index);
                }
            }
            int nameStart = start;
            int nameEnd = start + knownNameLength(start, lettersEnd);
            while (nameEnd < lettersEnd) {
                tokens.add(new Token(TokenType.NAME, input.substring(nameStart, nameEnd), nameStart, nameEnd));
                nameStart = nameEnd;
                nameEnd = nameStart + knownNameLength(nameStart, lettersEnd);
            }
            tokens.add(new Token(TokenType.NAME, input.substring(nameStart, index), nameStart, index));
        }

        /** {@return the length of the longest function or constant name at the index that ends by the limit, or 1} */
        private int knownNameLength(final int index, final int limit) {
            int longest = 1;
            for (final MathFunction function : MathFunction.values()) {
                longest = longer(longest, function.functionName(), index, limit);
            }
            for (final MathConstant constant : MathConstant.values()) {
                longest = longer(longest, constant.constantName(), index, limit);
            }
            longest = longer(longest, THETA_NAME, index, limit);
            return longest;
        }

        private int longer(final int longest, final String name, final int index, final int limit) {
            return name.length() > longest && index + name.length() <= limit && input.startsWith(name, index)
                    ? name.length() : longest;
        }

        private void skipDigits() {
            while (index < input.length() && isDigit(input.charAt(index))) {
                index++;
            }
        }

        private static boolean isDigit(final char c) {
            return c >= '0' && c <= '9';
        }

        private static boolean isLetter(final char c) {
            return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= GREEK_ALPHA && c <= GREEK_OMEGA);
        }
    }
}
