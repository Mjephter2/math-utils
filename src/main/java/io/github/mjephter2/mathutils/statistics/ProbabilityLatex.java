package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Writes probabilities and other results in LaTeX: exactly, and as decimals that show even very small ones. */
final class ProbabilityLatex {

    /** The longest LaTeX of an exact value that is shown. */
    private static final int LONGEST = 60;

    /** How many digits a decimal has, and the most it can have to show that it is not quite 1. */
    private static final int DIGITS = 4;
    private static final int MOST_DIGITS = 16;

    /** What is written after a number above 0 that is too small for a double. */
    private static final String TINY = " < 10^{-300}";

    private ProbabilityLatex() {
    }

    /**
     * {@return an equals sign, a value and its decimal with 4 digits, such as {@code  = \frac{1}{3} \approx 0.3333}
     * or {@code  = \frac{1}{4} = 0.25}} A whole number has no decimal, and a value that is long to write is
     * given as the decimal alone, as in {@code  \approx 0.3333}. A decimal has more digits when 4 of them would
     * make it look like 1 or -1, and a probability too small for a double is only said to be less than 10^(-300).
     */
    static String equal(final ExactValue value) {
        final String exact = value.toLatex();
        final boolean isShort = exact.length() <= LONGEST;
        if (isShort && value instanceof ExactNumber number && number.isInteger()) {
            return " = " + exact;
        }
        final BigDecimal rounded = rounded(value);
        if (rounded.signum() == 0) {
            return (isShort ? " = " + exact : "") + TINY;
        }
        final boolean isSame = value.isRational() && ExactNumber.of(rounded).equals(value);
        return (isShort ? " = " + exact : "") + (isSame ? " = " : " \\approx ") + decimal(rounded);
    }

    /**
     * {@return an almost-equal sign and a probability above 0 as a decimal, such as {@code  \approx 0.3333}}
     * A double of 0 stands for a probability too small for a double.
     */
    static String about(final double value) {
        return value == 0 ? TINY : " \\approx " + decimal(value);
    }

    /** {@return a number as a decimal with 4 digits, or with more when it would look like 1} */
    static String decimal(final double value) {
        return decimal(rounded(ExactNumber.of(value)));
    }

    /** {@return a fraction as a decimal, the way {@link #decimal(double)} writes it} */
    static String decimal(final ExactNumber value) {
        return decimal(rounded(value));
    }

    /** {@return whether the decimal of a fraction is not rounded} */
    static boolean isDecimal(final ExactNumber value) {
        return ExactNumber.of(rounded(value)).equals(value);
    }

    /** {@return a value rounded to 4 digits, or to more when it would round to 1 or -1} */
    private static BigDecimal rounded(final ExactValue value) {
        BigDecimal rounded = rounded(value, DIGITS);
        for (int digits = DIGITS + 1; digits <= MOST_DIGITS && rounded.abs().compareTo(BigDecimal.ONE) == 0; digits++) {
            rounded = rounded(value, digits);
        }
        return rounded;
    }

    private static BigDecimal rounded(final ExactValue value, final int digits) {
        final MathContext context = new MathContext(digits, RoundingMode.HALF_UP);
        if (value instanceof ExactNumber number && number.isRational()) {
            // a fraction can be too small or too large for a double
            return new BigDecimal(number.wholePart()).divide(new BigDecimal(number.denominator()), context);
        }
        return new BigDecimal(value.doubleValue(), context);
    }

    /** {@return a decimal written in full, or with a power of ten when it is very small or very large} */
    private static String decimal(final BigDecimal value) {
        final BigDecimal stripped = value.stripTrailingZeros();
        final int exponent = stripped.precision() - stripped.scale() - 1;
        if (exponent >= -4 && exponent <= 6) {
            return stripped.toPlainString();
        }
        return stripped.scaleByPowerOfTen(-exponent).toPlainString() + " \\cdot 10^{" + exponent + "}";
    }
}
