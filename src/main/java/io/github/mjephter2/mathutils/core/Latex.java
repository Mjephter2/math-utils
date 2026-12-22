package io.github.mjephter2.mathutils.core;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

    /**
     * The LaTeX for each lowercase Greek letter from α (U+03B1) to ω (U+03C9), in order; omicron
     * has no command of its own and is written o.
     */
    private static final String[] GREEK_SYMBOLS = {"\\alpha", "\\beta", "\\gamma", "\\delta", "\\epsilon",
        "\\zeta", "\\eta", "\\theta", "\\iota", "\\kappa", "\\lambda", "\\mu", "\\nu", "\\xi", "o", "\\pi",
        "\\rho", "\\varsigma", "\\sigma", "\\tau", "\\upsilon", "\\phi", "\\chi", "\\psi", "\\omega"};

    /** The decimal places a value is rounded to when it is shown as an approximation. */
    public static final int APPROXIMATION_PLACES = 4;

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

    /**
     * {@return a number rounded to {@value #APPROXIMATION_PLACES} decimal places, written without
     * trailing zeros, such as {@code "1.2071"}, {@code "-0.4142"} or {@code "3"}} The text is the
     * same in plain text and LaTeX.
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static String rounded(final double value) {
        requireFinite(value);
        final BigDecimal rounded = BigDecimal.valueOf(value)
                .setScale(APPROXIMATION_PLACES, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.signum() == 0 ? "0" : rounded.toPlainString();
    }

    /**
     * {@return whether a number is written in full by {@link #rounded(double)}: it has at most
     * {@value #APPROXIMATION_PLACES} decimal places}
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static boolean isShort(final double value) {
        requireFinite(value);
        return BigDecimal.valueOf(value).stripTrailingZeros().scale() <= APPROXIMATION_PLACES;
    }

    /**
     * {@return a number as plain text for a reader checking a value: in full when it is short, as
     * {@link #isShort(double)} tells, otherwise {@code "about "} and its rounded value, such as
     * {@code "about 2.4142"}}
     * @param value the number; must be finite
     * @throws IllegalArgumentException when the number is NaN (not a number) or infinite
     */
    public static String about(final double value) {
        return isShort(value) ? rounded(value) : "about " + rounded(value);
    }

    /**
     * {@return an exact number as plain text followed by its rounded value, such as
     * {@code "(1 - √2)/2 ≈ -0.2071"}, {@code "e^2 ≈ 7.3891"} or {@code "1/3 ≈ 0.3333"}; a rational number with at most
     * {@value #APPROXIMATION_PLACES} decimal places, such as {@code "3"} or {@code "1/4"}, is
     * written alone}
     * @param value the number; never null
     * @throws IllegalArgumentException when the number is null
     */
    public static String approximate(final ExactValue value) {
        return withApproximation(value, value == null ? null : value.toString(), " \u2248 ");
    }

    /**
     * {@return an exact number as LaTeX followed by its rounded value, the way
     * {@link #approximate(ExactValue)} writes it as plain text, such as
     * {@code \frac{1 - \sqrt{2}}{2} \approx -0.2071}}
     * @param value the number; never null
     * @throws IllegalArgumentException when the number is null
     */
    public static String approximateLatex(final ExactValue value) {
        return withApproximation(value, value == null ? null : value.toLatex(), " \\approx ");
    }

    private static String withApproximation(final ExactValue value, final String text, final String sign) {
        if (value == null) {
            throw new IllegalArgumentException("Only a number can be approximated");
        }
        final double approximation = value.doubleValue();
        return value.isRational() && isShort(approximation) ? text : text + sign + rounded(approximation);
    }

    private static void requireFinite(final double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Only a finite number can be written: " + value);
        }
    }

    /** {@return the simple fraction a long decimal stands for, or nothing for a short decimal or no such fraction} */
    private static Optional<ExactNumber> fraction(final double value) {
        requireFinite(value);
        if (value == 0 || BigDecimal.valueOf(value).stripTrailingZeros().precision() <= 15) {
            return Optional.empty();
        }
        return ExactNumber.nearbyFraction(value);
    }

    /** {@return a finite number written in full as a decimal, without an exponent or a trailing .0} */
    static String decimal(final double value) {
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
        } else if (base.length() == 1 && base.charAt(0) >= '\u03b1' && base.charAt(0) <= '\u03c9') {
            written = GREEK_SYMBOLS[base.charAt(0) - '\u03b1'];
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
    public static String set(final RealSet set, final Map<Double, ? extends ExactValue> exactValues) {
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

    private static String bound(final double bound, final Map<Double, ? extends ExactValue> exactValues) {
        if (Double.isInfinite(bound)) {
            return bound > 0 ? "\\infty" : "-\\infty";
        }
        final ExactValue exact = exactValues.get(bound + 0.0);
        return exact != null ? exact.toLatex() : number(bound);
    }
}
