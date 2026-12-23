package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.sets.FiniteSet;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A rule that tells whether x is related to y, such as x divides y (see {@link RelationExpressions}). */
final class RelationRule {

    /** The signs, longer ones before those they start with. */
    private static final Pattern SIGN = Pattern.compile(
            "<=|>=|!=|==|[=<>\u2264\u2265\u2260\u2261\u2286|\u2223]|\\bdivides\\b|\\bsubset\\b");
    private static final Pattern MODULUS = Pattern.compile("(\\(\\s*mod\\s+(\\d+)\\s*\\)|\\bmod\\s+(\\d+))\\s*$");

    /** The most binary digits a power may have, so that a rule such as x^9^9^9 cannot run on. */
    private static final int MAX_BITS = 10_000;

    private final String text;
    private final String sign;
    private final Expression left;
    private final Expression right;
    /** What the sides are compared by, for a rule that ends in (mod n), or null. */
    private final ExactNumber modulus;

    private RelationRule(final String text, final String sign, final Expression left, final Expression right,
                         final ExactNumber modulus) {
        this.text = text;
        this.sign = sign;
        this.left = left;
        this.right = right;
        this.modulus = modulus;
    }

    /**
     * {@return the rule a text describes}
     * @throws ParseException when the text cannot be read as a rule
     */
    static RelationRule parse(final String text) {
        final Matcher mod = MODULUS.matcher(text);
        ExactNumber modulus = null;
        int end = text.length();
        if (mod.find()) {
            end = mod.start();
            modulus = ExactNumber.of(new BigDecimal(mod.group(2) != null ? mod.group(2) : mod.group(3)));
            if (modulus.signum() == 0) {
                throw new ParseException("The number after mod must be at least 1", text, end);
            }
        }
        final Matcher matcher = SIGN.matcher(text).region(0, end);
        if (!matcher.find()) {
            throw new ParseException("A rule needs a sign such as =, <, \u2264 or divides, as in x < y", text, end);
        }
        final int signStart = matcher.start();
        final int signEnd = matcher.end();
        final String sign = named(matcher.group());
        if (matcher.find()) {
            throw new ParseException(sign.equals("divides") && text.charAt(signStart) == '|'
                    ? "Write abs(x - y) for |x - y|" : "A rule has only one sign", text, matcher.start());
        }
        if (sign.equals("\u2261") && modulus == null) {
            throw new ParseException("Add the number to divide by at the end, as in x \u2261 y (mod 3)", text, text.length());
        }
        if (modulus != null && !sign.equals("\u2261") && !sign.equals("=")) {
            throw new ParseException("Only \u2261 or = goes with mod, as in x \u2261 y (mod 3)", text, signStart);
        }
        return new RelationRule(text, sign, side(text, 0, signStart), side(text, signEnd, end), modulus);
    }

    /** {@return the one way a sign is written here, of the several it can be typed} */
    private static String named(final String sign) {
        return switch (sign) {
            case "==" -> "=";
            case "!=" -> "\u2260";
            case "<=" -> "\u2264";
            case ">=" -> "\u2265";
            case "|", "\u2223" -> "divides";
            case "subset" -> "\u2286";
            default -> sign;
        };
    }

    /** {@return the formula on one side, read with spaces before it so that places in it are places in the text} */
    private static Expression side(final String text, final int start, final int end) {
        try {
            return ExpressionParser.parse(" ".repeat(start) + text.substring(start, end));
        } catch (final ParseException e) {
            final String message = e.getMessage();
            throw new ParseException(message.substring(0, message.lastIndexOf(" at index " + e.getIndex())), text,
                    e.getIndex());
        }
    }

    /**
     * {@return whether x is related to y}
     * @throws ParseException when the rule does not fit the kind of elements
     */
    boolean holds(final Object x, final Object y) {
        if (this.modulus == null && this.left instanceof VariableReference first
                && this.right instanceof VariableReference second) {
            final Object a = this.valueOf(first, x, y);
            final Object b = this.valueOf(second, x, y);
            switch (this.sign) {
                case "=":
                    return a.equals(b);
                case "\u2260":
                    return !a.equals(b);
                case "\u2286":
                    return this.set(a, first).isSubsetOf(this.set(b, second));
                default:
                    break;
            }
        }
        if (this.sign.equals("\u2286")) {
            throw new ParseException("Only x and y can stand beside \u2286", this.text, 0);
        }
        final Evaluator evaluator = new Evaluator(x, y);
        final Optional<ExactNumber> a = evaluator.fold(this.left);
        final Optional<ExactNumber> b = evaluator.fold(this.right);
        return a.isPresent() && b.isPresent() && this.compare(a.get(), b.get());
    }

    private boolean compare(final ExactNumber a, final ExactNumber b) {
        if (this.modulus != null) {
            return a.subtract(b).divide(this.modulus).isInteger();
        }
        if (this.sign.equals("divides")) {
            return a.isInteger() && b.isInteger() && (a.signum() == 0 ? b.signum() == 0 : b.divide(a).isInteger());
        }
        final int order = a.subtract(b).signum();
        return switch (this.sign) {
            case "=" -> order == 0;
            case "\u2260" -> order != 0;
            case "<" -> order < 0;
            case "\u2264" -> order <= 0;
            case ">" -> order > 0;
            default -> order >= 0;
        };
    }

    /** {@return the element a variable stands for: x or a the first one, y or b the second} */
    private Object valueOf(final VariableReference variable, final Object x, final Object y) {
        return switch (variable.variable().getName()) {
            case "x", "a" -> x;
            case "y", "b" -> y;
            default -> throw new ParseException("A rule is about x and y only, not " + variable.variable().getName(),
                    this.text, variable.start());
        };
    }

    @SuppressWarnings("unchecked")
    private FiniteSet<Object> set(final Object element, final VariableReference variable) {
        if (element instanceof FiniteSet<?> set) {
            return (FiniteSet<Object>) set;
        }
        throw new ParseException("\u2286 compares sets, and " + element + " is not a set", this.text, variable.start());
    }

    /** Works out a side for one pair exactly, or gives nothing when it divides by 0. */
    private final class Evaluator extends TreeFold<Optional<ExactNumber>> {

        private final Object x;
        private final Object y;

        Evaluator(final Object x, final Object y) {
            this.x = x;
            this.y = y;
        }

        @Override
        protected Optional<ExactNumber> leaf(final Expression node) {
            if (node instanceof NumberLiteral number) {
                return Optional.of(ExactNumber.of(number.value()));
            }
            if (node instanceof VariableReference variable) {
                final Object element = valueOf(variable, this.x, this.y);
                if (element instanceof ExactNumber number) {
                    return Optional.of(number);
                }
                throw new ParseException("This rule is for numbers, and " + element + " is not a number",
                        RelationRule.this.text, variable.start());
            }
            throw this.unknown(node);
        }

        @Override
        protected Optional<ExactNumber> negation(final Negation node, final Optional<ExactNumber> operand) {
            return operand.map(ExactNumber::negate);
        }

        @Override
        protected Optional<ExactNumber> call(final FunctionCall node, final Optional<ExactNumber> argument) {
            if (node.function() != MathFunction.ABS) {
                throw this.unknown(node);
            }
            return argument.map(value -> value.signum() < 0 ? value.negate() : value);
        }

        @Override
        protected Optional<ExactNumber> binary(final BinaryOperation node, final Optional<ExactNumber> left,
                                               final Optional<ExactNumber> right) {
            if (left.isEmpty() || right.isEmpty()) {
                return Optional.empty();
            }
            final ExactNumber a = left.get();
            final ExactNumber b = right.get();
            return switch (node.operator()) {
                case ADD -> Optional.of(a.add(b));
                case SUBTRACT -> Optional.of(a.subtract(b));
                case MULTIPLY -> Optional.of(a.multiply(b));
                case DIVIDE -> b.signum() == 0 ? Optional.empty() : Optional.of(a.divide(b));
                case POWER -> this.power(node, a, b);
            };
        }

        private Optional<ExactNumber> power(final BinaryOperation node, final ExactNumber base,
                                            final ExactNumber exponent) {
            if (!exponent.isInteger()) {
                throw new ParseException("Only whole numbers can be exponents here, not " + exponent,
                        RelationRule.this.text, node.right().start());
            }
            final BigInteger times = exponent.wholePart().abs();
            final int bits = Math.max(base.wholePart().bitLength(), base.denominator().bitLength());
            if (times.multiply(BigInteger.valueOf(bits)).compareTo(BigInteger.valueOf(MAX_BITS)) > 0) {
                throw new ParseException("This power is too large to work out: " + base + "^" + exponent,
                        RelationRule.this.text, node.start());
            }
            if (exponent.signum() < 0 && base.signum() == 0) {
                return Optional.empty();
            }
            final int count = times.intValueExact();
            final ExactNumber power = ExactNumber.of(new BigDecimal(base.wholePart().pow(count)))
                    .divide(ExactNumber.of(new BigDecimal(base.denominator().pow(count))));
            return Optional.of(exponent.signum() < 0 ? ExactNumber.ONE.divide(power) : power);
        }

        private ParseException unknown(final Expression node) {
            return new ParseException("A rule can use numbers, x, y, + - * / ^ and abs", RelationRule.this.text,
                    node.start());
        }
    }
}
