package io.github.mjephter2.mathutils.core;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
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
     * {@code "2"}, {@code "0.5"} or {@code "-3"}} A double whose decimal runs to more than 15
     * significant digits and which stands for a simple fraction, as {@link ExactNumber#of(double)}
     * reads it, is written as that fraction: 1.0 / 3 is {@code \frac{1}{3}}.
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static String number(final double value) {
        return fraction(value).map(ExactNumber::toLatex).orElseGet(() -> decimal(value));
    }

    /**
     * {@return a number written as plain text, the way {@link #number(double)} writes it as LaTeX,
     * such as {@code "0.5"}, {@code "-3"} or {@code "1/3"}}
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static String plainNumber(final double value) {
        return fraction(value).map(ExactNumber::toString).orElseGet(() -> decimal(value));
    }

    /** {@return the simple fraction a long decimal stands for, or nothing for a short decimal or no such fraction} */
    private static Optional<ExactNumber> fraction(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Only a finite number can be written: " + value);
        }
        if (value == 0 || BigDecimal.valueOf(value).stripTrailingZeros().precision() <= 15) {
            return Optional.empty();
        }
        return ExactNumber.nearbyFraction(value);
    }

    private static String decimal(final double value) {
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
        return set(set, Map.of());
    }

    /**
     * {@return a set of real numbers written as LaTeX as {@link #set(RealSet)} writes it, with each
     * bound that has an exact value written exactly, such as {@code (-\sqrt{2}, \sqrt{2})}}
     * @param set the set; never null
     * @param exactValues the exact value of each bound that has one, keyed by the bound; never null
     * @throws NullPointerException when the set or the map is null
     */
    public static String set(final RealSet set, final Map<Double, ExactNumber> exactValues) {
        if (exactValues == null) {
            throw new NullPointerException("The exact values cannot be null");
        }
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
                text.append("\\{").append(bound(interval.getLowerBound(), exactValues)).append("\\}");
            } else {
                text.append(interval.isIncludeLowerBound() ? "[" : "(")
                        .append(bound(interval.getLowerBound(), exactValues))
                        .append(", ").append(bound(interval.getUpperBound(), exactValues))
                        .append(interval.isIncludeUpperBound() ? "]" : ")");
            }
        }
        return text.toString();
    }

    private static String bound(final double bound, final Map<Double, ExactNumber> exactValues) {
        if (Double.isInfinite(bound)) {
            return bound > 0 ? "\\infty" : "-\\infty";
        }
        final ExactNumber exact = exactValues.get(bound + 0.0);
        return exact != null ? exact.toLatex() : number(bound);
    }
}
