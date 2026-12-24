package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.parser.ParseException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * The values of the unknown functions of a {@link DifferentialSystem} at one point, such as x(0) = 1 and y(0) = 2, which
 * pick one of its solutions.
 *
 * @param point the point t₀, known exactly
 * @param values the value of each function there, by its name; at least one
 * @since 2.0.0
 */
public record SystemConditions(ExactNumber point, Map<String, ExactNumber> values) {

    /**
     * Checks the parts and makes an unchangeable copy of the values.
     * @param point the point
     * @param values the value of each function, by its name
     * @throws NullPointerException when a part, a name or a value is null
     * @throws IllegalArgumentException when there are no values
     */
    public SystemConditions {
        Objects.requireNonNull(point, "point");
        values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
        values.forEach((name, value) -> {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(value, name);
        });
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Starting values need the value of at least one function");
        }
    }

    /**
     * {@return the conditions written in the given text, such as {@code "x(0) = 1, y(0) = 2"}} They are separated by
     * commas or semicolons, in any order. The point and the values are fractions or square roots, such as 1/2 or sqrt(3).
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when a condition is not written this way, when a number is not known exactly, when the
     * conditions are at two points, or when the value of a function is given twice
     */
    public static SystemConditions parse(final String text) {
        final Map<String, ExactNumber> values = new LinkedHashMap<>();
        ExactNumber point = null;
        int start = 0;
        for (final String piece : Objects.requireNonNull(text, "text").split("[,;]", -1)) {
            final Matcher matcher = InitialConditions.CONDITION.matcher(piece);
            if (!matcher.matches() || !matcher.group(2).isEmpty()) {
                throw new ParseException("Expected a starting value such as x(0) = 1", text, start);
            }
            final ExactNumber at = InitialConditions.number(text, matcher.group(3), start + matcher.start(3));
            if (point != null && !point.equals(at)) {
                throw new ParseException("Expected every starting value to be at the same point", text, start);
            }
            point = at;
            if (values.put(matcher.group(1), InitialConditions.number(text, matcher.group(4), start + matcher.start(4)))
                    != null) {
                throw new ParseException("The starting value of " + matcher.group(1) + " is given twice", text, start);
            }
            start += piece.length() + 1;
        }
        return new SystemConditions(point, values);
    }

    /** {@return the conditions as text, such as {@code x(0) = 1, y(0) = 2}} */
    @Override
    public String toString() {
        return this.values.entrySet().stream().map(value -> value.getKey() + "(" + this.point + ") = " + value.getValue())
                .collect(Collectors.joining(", "));
    }
}
