package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.ParseException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The values of an unknown function and its derivatives at one point, such as y(0) = 1 and y'(0) = 2, which
 * pick one solution of a {@link DifferentialEquation}.
 *
 * @param functionName the name of the function, such as y
 * @param point the point x₀, known exactly
 * @param values the values y(x₀), y'(x₀), y''(x₀) and so on, in that order; at least one
 * @since 2.0.0
 */
public record InitialConditions(String functionName, ExactNumber point, List<ExactNumber> values) {

    /** One condition: a name, any primes, a point in parentheses, = and a value. */
    static final Pattern CONDITION = Pattern.compile("\\s*([A-Za-z])([" + EquationReader.PRIMES
            + "]*)\\s*\\((.*)\\)\\s*=(.*)");

    /**
     * Checks the parts and makes an unchangeable copy of the values.
     * @param functionName the name of the function
     * @param point the point
     * @param values the values of the function and its derivatives there, in order
     * @throws NullPointerException when a part or a value is null
     * @throws IllegalArgumentException when there are no values
     */
    public InitialConditions {
        Objects.requireNonNull(functionName, "functionName");
        Objects.requireNonNull(point, "point");
        values = List.copyOf(values);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Starting values need at least the value of the function");
        }
    }

    /**
     * {@return the conditions written in the given text, such as {@code "y(0) = 1, y'(0) = 2"}} They are
     * separated by commas or semicolons, in any order. The point and the values are fractions or square roots,
     * such as 1/2 or sqrt(3).
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when a condition is not written this way, when a number is not known exactly, when
     * the conditions are for two functions or at two points, or when a derivative is given twice or without the
     * ones below it
     */
    public static InitialConditions parse(final String text) {
        Objects.requireNonNull(text, "text");
        final Map<Integer, ExactNumber> values = new TreeMap<>();
        String function = null;
        ExactNumber point = null;
        int start = 0;
        for (final String piece : text.split("[,;]", -1)) {
            final Matcher matcher = CONDITION.matcher(piece);
            if (!matcher.matches()) {
                throw new ParseException("Expected a starting value such as y(0) = 1", text, start);
            }
            final ExactNumber at = number(text, matcher.group(3), start + matcher.start(3));
            if (function != null && !(function.equals(matcher.group(1)) && at.equals(point))) {
                throw new ParseException("Expected every starting value to be for the same function at the same point",
                        text, start);
            }
            function = matcher.group(1);
            point = at;
            final ExactNumber value = number(text, matcher.group(4), start + matcher.start(4));
            if (values.put(EquationReader.primes(matcher.group(2)), value) != null) {
                throw new ParseException("A starting value is given twice", text, start);
            }
            start += piece.length() + 1;
        }
        for (int order = 0; order < values.size(); order++) {
            if (!values.containsKey(order)) {
                throw new ParseException("The starting value of " + function + "'".repeat(order) + " is missing", text, 0);
            }
        }
        return new InitialConditions(function, point, new ArrayList<>(values.values()));
    }

    /** {@return the exact number that a part of a text stands for, where the part begins at the given index} */
    static ExactNumber number(final String text, final String part, final int start) {
        try {
            return ExactConstants.of(ExpressionParser.parse(part)).orElseThrow(() -> new ParseException(
                    "Expected a fraction or a square root", text, start));
        } catch (ParseException e) {
            throw e.getInput().equals(text) ? e
                    : new ParseException(EquationReader.problem(e), text, start + e.getIndex());
        }
    }

    /** {@return the conditions as text, such as {@code y(0) = 1, y'(0) = 2}} */
    @Override
    public String toString() {
        final StringBuilder text = new StringBuilder();
        for (int order = 0; order < this.values.size(); order++) {
            text.append(order == 0 ? "" : ", ").append(this.functionName).append("'".repeat(order)).append('(')
                    .append(this.point).append(") = ").append(this.values.get(order));
        }
        return text.toString();
    }
}
