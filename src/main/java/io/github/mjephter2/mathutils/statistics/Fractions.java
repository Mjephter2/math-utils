package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Helpers for the fractions that distributions are made of. */
final class Fractions {

    private Fractions() {
    }

    /**
     * Checks that a number is a probability.
     * @throws IllegalArgumentException when the number is null, not a fraction, or not from 0 to 1
     */
    static void requireProbability(final ExactNumber value) {
        if (value == null || !value.isRational() || value.signum() < 0
                || value.subtract(ExactNumber.ONE).signum() > 0) {
            throw new IllegalArgumentException("A probability is a fraction from 0 to 1, not " + value);
        }
    }

    /** {@return the fraction top/bottom, in lowest terms} */
    static ExactNumber of(final BigInteger top, final BigInteger bottom) {
        return ExactNumber.of(new BigDecimal(top)).divide(ExactNumber.of(new BigDecimal(bottom)));
    }
}
