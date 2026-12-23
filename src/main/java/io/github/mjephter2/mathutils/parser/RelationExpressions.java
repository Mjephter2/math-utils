package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.sets.FiniteRelation;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.OrderedPair;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads relations between finite sets written as text, either as a rule such as
 * {@code "x divides y"} or as a set of pairs such as <code>"{(1, 2), (2, 3)}"</code>.
 *
 * <p>A rule tells when x is related to y; a and b can be written in their place. It has one sign
 * between two sides:</p>
 * <ul>
 *   <li>{@code =}, {@code ≠} (or {@code !=}), {@code <}, {@code ≤} (or {@code <=}), {@code >} and
 *       {@code ≥} (or {@code >=}) compare numbers. {@code x = y} and {@code x ≠ y} compare elements
 *       of every kind;</li>
 *   <li>{@code divides} (or {@code |}) is for whole numbers: x divides y when y is a multiple of x;</li>
 *   <li>{@code ≡} with {@code (mod n)} at the end tells that the sides have the same remainder for the
 *       whole number n, as in {@code x ≡ y (mod 3)}; {@code =} can be written for {@code ≡};</li>
 *   <li>{@code x ⊆ y} (or {@code x subset y}) is for elements that are sets.</li>
 * </ul>
 *
 * <p>A side is a formula with numbers, {@code + - * / ^}, brackets and {@code abs}, as in
 * {@code abs(x - y) <= 1} or {@code y = x^2}, worked out exactly. A pair for which it has no value,
 * such as 1/x for x = 0, is not in the relation.</p>
 *
 * @since 2.0.0
 */
public final class RelationExpressions {

    /** The most pairs A × B may have, since a rule is tested for every one. */
    public static final int MAX_PAIRS = 10_000;

    private RelationExpressions() {
    }

    /**
     * {@return the relation from a set to a set that a text describes}
     * @param source the set x comes from, with elements as {@link SetExpressions} reads them
     * @param target the set y comes from
     * @param text the rule or the set of pairs
     * @throws ParseException when the text cannot be read, holds a pair with an element outside the
     *     sets, or has a rule that does not fit the kind of elements
     * @throws IllegalArgumentException when the text is null, or the sets have more than
     *     {@value #MAX_PAIRS} pairs between them
     */
    public static FiniteRelation<Object, Object> parse(final FiniteSet<Object> source, final FiniteSet<Object> target,
                                                       final String text) {
        if (text == null) {
            throw new IllegalArgumentException("Some text is needed");
        }
        if ((long) source.cardinality() * target.cardinality() > MAX_PAIRS) {
            throw new IllegalArgumentException("The sets have more than " + MAX_PAIRS + " pairs between them, too many "
                    + "to test");
        }
        final String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            throw new ParseException("Write a rule such as x < y, or pairs such as {(1, 2), (2, 3)}", text, 0);
        }
        return trimmed.startsWith("{") || trimmed.startsWith("\u2205") ? pairs(source, target, text)
                : FiniteRelation.where(source, target, RelationRule.parse(text)::holds);
    }

    private static FiniteRelation<Object, Object> pairs(final FiniteSet<Object> source, final FiniteSet<Object> target,
                                                        final String text) {
        final List<OrderedPair<Object, Object>> pairs = new ArrayList<>();
        for (final Object element : SetExpressions.evaluate(text)) {
            if (!(element instanceof OrderedPair<?, ?> pair)) {
                throw new ParseException("A relation holds pairs such as (1, 2), and " + element + " is not a pair", text, 0);
            }
            pairs.add(new OrderedPair<>(pair.first(), pair.second()));
        }
        try {
            return FiniteRelation.of(source, target, FiniteSet.of(pairs));
        } catch (final IllegalArgumentException outside) {
            throw new ParseException(outside.getMessage(), text, 0);
        }
    }
}
