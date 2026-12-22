package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;

import java.util.Optional;

/**
 * A number known exactly, such as 1/3, (1 + √5)/2 or e², that can be written in full as plain
 * text ({@link Object#toString()}) and as LaTeX, and approximated as a double.
 *
 * <p>These are the only kinds of exact value, as the arithmetic between them has to know each one.
 * A later version may add another kind, so code that tells them apart needs a default case.
 *
 * @see ExactNumber
 * @see ExactPower
 * @see ExactScaledPower
 * @see ExactExponential
 * @see ExactLogarithm
 */
public sealed interface ExactValue
        permits ExactNumber, ExactPower, ExactScaledPower, ExactExponential, ExactLogarithm {

    /**
     * {@return the double nearest this number}
     */
    double doubleValue();

    /**
     * {@return this number written as LaTeX, such as {@code \frac{1}{3}} or {@code e^{2}}}
     */
    String toLatex();

    /**
     * {@return whether this number is rational: a fraction of two whole numbers}
     */
    boolean isRational();

    /**
     * {@return -1, 0 or 1 as this number is negative, zero or positive}
     */
    int signum();

    /**
     * {@return this number plus another, when the sum can be held exactly, such as
     * 36·2^(2/3)/7 + (36·2^(2/3) + 48)/7 = (72·2^(2/3) + 48)/7 or (ln(2) - 1)/2 + 2ln(2) - 1 =
     * (5ln(2) - 3)/2; empty when it cannot, such as √2 + √3 or e + ln(2)}
     * @param other the number to add
     */
    default Optional<ExactValue> plus(final ExactValue other) {
        return ExactArithmetic.add(this, other);
    }

    /**
     * {@return this number times another, when the product can be held exactly, such as
     * e^2 · 3/2 = 3e^2/2 or √2 · √3 = √6; empty when it cannot, such as e · ln(2)}
     * @param other the number to multiply by
     */
    default Optional<ExactValue> times(final ExactValue other) {
        return ExactArithmetic.multiply(this, other);
    }
}
