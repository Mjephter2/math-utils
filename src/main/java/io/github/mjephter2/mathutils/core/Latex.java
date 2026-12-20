package io.github.mjephter2.mathutils.core;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Writes numbers and variable names as LaTeX, the typesetting language most math sites render.
 *
 * <p>Numbers are written in full, without an exponent or a trailing .0. A variable keeps its
 * name; a name of several letters is set in italics as one word ({@code \mathit{speed}}), a
 * Greek letter's name becomes that letter ({@code theta} is {@code \theta}), and trailing digits
 * or a part after an underscore become a subscript ({@code x1} and {@code x_1} are both
 * {@code x_{1}}).
 */
public final class Latex {

    private static final Set<String> GREEK = Set.of("alpha", "beta", "gamma", "delta", "epsilon",
            "zeta", "eta", "theta", "iota", "kappa", "lambda", "mu", "nu", "xi", "rho", "sigma", "tau",
            "upsilon", "phi", "chi", "psi", "omega", "Gamma", "Delta", "Theta", "Lambda", "Xi", "Sigma",
            "Upsilon", "Phi", "Psi", "Omega");

    private Latex() {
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
     * {@return a variable's name written as LaTeX, as the class description sets out, such as
     * {@code x_{1}}, {@code \theta} or {@code \mathit{speed}}}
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
    /**
     * {@return a set of real numbers written as LaTeX in interval notation, such as
     * {@code (-\infty, 0) \cup \{1\} \cup [2, 3]}} The empty set is {@code \varnothing} and the
     * whole line is {@code \mathbb{R}}.
     * @param set the set; never null
     * @throws NullPointerException when the set is null
     */
    public static String set(final RealSet set) {
        if (set.isEmpty()) {
            return "\\varnothing";
        }
        if (set.isAll()) {
            return "\\mathbb{R}";
        }
        final StringBuilder text = new StringBuilder();
        for (final Range interval : set.getIntervals()) {
            if (!text.isEmpty()) {
                text.append(" \\cup ");
            }
            if (interval.getLowerBound() == interval.getUpperBound()) {
                text.append("\\{").append(number(interval.getLowerBound())).append("\\}");
            } else {
                text.append(interval.isIncludeLowerBound() ? "[" : "(").append(bound(interval.getLowerBound()))
                        .append(", ").append(bound(interval.getUpperBound()))
                        .append(interval.isIncludeUpperBound() ? "]" : ")");
            }
        }
        return text.toString();
    }

    private static String bound(final double bound) {
        if (Double.isInfinite(bound)) {
            return bound > 0 ? "\\infty" : "-\\infty";
        }
        return number(bound);
    }
}
