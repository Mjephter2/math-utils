package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.OrderedPair;
import io.github.mjephter2.mathutils.sets.Tuple;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Writes the elements of sets as LaTeX. */
public final class SetLatex {

    /** The longest list a step writes in full. */
    public static final int LONGEST_LIST = 20;

    /** How many entries of a longer list come before the dots; the last one comes after them. */
    private static final int BEFORE_DOTS = 10;

    private SetLatex() {
    }

    /**
     * {@return an element as LaTeX: sets, pairs, tuples and exact numbers as they are written in math,
     * whole numbers as digits, and anything else as its text}
     * @param element the element
     */
    public static String of(final Object element) {
        if (element instanceof FiniteSet<?> set) {
            return set.toLatex();
        }
        if (element instanceof OrderedPair<?, ?> pair) {
            return pair.toLatex();
        }
        if (element instanceof Tuple<?> tuple) {
            return tuple.toLatex();
        }
        if (element instanceof ExactValue number) {
            return number.toLatex();
        }
        if (element instanceof Integer || element instanceof Long || element instanceof BigInteger) {
            return element.toString();
        }
        return "\\text{" + escaped(element.toString()) + "}";
    }

    /** {@return a text with the characters that mean something in LaTeX written so that they show} */
    private static String escaped(final String text) {
        final StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            switch (c) {
                case '\\' -> escaped.append("\\textbackslash{}");
                case '^' -> escaped.append("\\textasciicircum{}");
                case '~' -> escaped.append("\\textasciitilde{}");
                case '_', '{', '}', '%', '#', '$', '&' -> escaped.append('\\').append(c);
                default -> escaped.append(c);
            }
        }
        return escaped.toString();
    }

    /**
     * {@return a list in LaTeX as a set: in braces, or ∅ for an empty list}
     * @param list the elements as they are written between the braces
     */
    public static String braces(final String list) {
        return list.isEmpty() ? "\\varnothing" : "\\{" + list + "\\}";
    }

    /**
     * {@return the elements in LaTeX with commas between them}
     * @param elements the elements
     */
    public static String list(final Iterable<?> elements) {
        final List<String> parts = new ArrayList<>();
        elements.forEach(element -> parts.add(of(element)));
        return StringUtils.join(parts, ", ", "", "");
    }

    /**
     * {@return the entries written and joined with commas, with dots for those between the first few and
     * the last of a long list}
     * @param entries the entries
     * @param written writes one entry as LaTeX
     * @param <T> the type of the entries
     */
    public static <T> String shortened(final List<T> entries, final Function<? super T, String> written) {
        final boolean isLong = entries.size() > LONGEST_LIST;
        final List<String> parts = new ArrayList<>();
        entries.subList(0, isLong ? BEFORE_DOTS : entries.size()).forEach(entry -> parts.add(written.apply(entry)));
        if (isLong) {
            parts.add("\\ldots");
            parts.add(written.apply(entries.get(entries.size() - 1)));
        }
        return StringUtils.join(parts, ", ", "", "");
    }
}
