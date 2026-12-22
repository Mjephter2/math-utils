package io.github.mjephter2.mathutils.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collector;

/**
 * This class contains utility methods for String manipulation.
 */
public final class StringUtils {

    /**
     * Trims the trailing and leading plus sign from the given StringBuilder
     * @param str : StringBuilder to trim
     * @return the trimmed StringBuilder
     */
    public static String trimTrailingLeadingPlus(final String str) {
        if (str.length() == 0) {
            return "";
        }

        StringBuilder strBldr = new StringBuilder(str.trim());

        boolean done = false;

        while (!done) {
            if (strBldr.charAt(0) == '+') {
                strBldr.deleteCharAt(0);
                strBldr = new StringBuilder(strBldr.toString().trim());
            } else {
                done = true;
            }
        }

        done = false;
        while (!done) {
            if (strBldr.charAt(strBldr.length() - 1) == '+') {
                strBldr.deleteCharAt(strBldr.length() - 1);
                strBldr = new StringBuilder(strBldr.toString().trim());
            } else {
                done = true;
            }
        }

        return strBldr.toString();
    }

    /**
     * Joins texts with a delimiter between them, inside a prefix and a suffix, as
     * {@code String.join} and {@code StringJoiner} do. The library uses this instead of
     * {@code StringJoiner}, which TeaVM's class library does not have, so the library can be
     * compiled to WebAssembly with TeaVM.
     *
     * @param parts     the texts to join, in order
     * @param delimiter the text between two parts
     * @param prefix    the text before the first part
     * @param suffix    the text after the last part
     * @return prefix, then the parts separated by the delimiter, then suffix
     */
    public static String join(final Iterable<? extends CharSequence> parts, final CharSequence delimiter,
                              final CharSequence prefix, final CharSequence suffix) {
        final StringBuilder text = new StringBuilder().append(prefix);
        boolean first = true;
        for (final CharSequence part : parts) {
            if (!first) {
                text.append(delimiter);
            }
            text.append(part);
            first = false;
        }
        return text.append(suffix).toString();
    }

    /**
     * {@return a collector that joins texts as {@link #join} does, like
     * {@code Collectors.joining(delimiter, prefix, suffix)} without using {@code StringJoiner}}
     *
     * @param delimiter the text between two parts
     * @param prefix    the text before the first part
     * @param suffix    the text after the last part
     */
    public static Collector<CharSequence, ?, String> joining(final CharSequence delimiter,
                                                             final CharSequence prefix, final CharSequence suffix) {
        return Collector.<CharSequence, List<CharSequence>, String>of(
                ArrayList::new,
                List::add,
                (left, right) -> {
                    left.addAll(right);
                    return left;
                },
                parts -> join(parts, delimiter, prefix, suffix));
    }

    /**
     * {@return a collector that joins texts with a delimiter between them, like
     * {@code Collectors.joining(delimiter)} without using {@code StringJoiner}}
     *
     * @param delimiter the text between two parts
     */
    public static Collector<CharSequence, ?, String> joining(final CharSequence delimiter) {
        return joining(delimiter, "", "");
    }

    /**
     * {@return a number as text, without ".0" when it is whole: "2" rather than "2.0", "0" for -0.0,
     * and "2.5" as it is} Whole numbers from 10¹⁵ on are written as Java writes them, such as
     * "1.0E15".
     * @param value the number
     */
    public static String number(final double value) {
        if (value == Math.rint(value) && Math.abs(value) < 1e15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }

    private StringUtils() {
    }
}
