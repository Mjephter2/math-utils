package io.github.mjephter2.mathutils.core;

/**
 * A number known exactly, such as 1/3, (1 + √5)/2 or e², that can be written in full as plain
 * text ({@link Object#toString()}) and as LaTeX, and approximated as a double.
 *
 * @see ExactNumber
 * @see ExactPower
 */
public interface ExactValue {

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
}
