package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.math.BigDecimal;
import java.math.BigInteger;

/** Helpers for the fractions that distributions are made of. */
final class Fractions {

    /** The most bits the denominator of a probability can have; 100,000 digits have about 332,000. */
    private static final int LARGEST_BITS = 332_000;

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

    /**
     * Checks that a number is a fraction or a whole number.
     * @throws IllegalArgumentException when the number is null or holds a square root
     */
    static void requireFraction(final ExactNumber value) {
        if (value == null || !value.isRational()) {
            throw new IllegalArgumentException("A whole number or fraction is needed, not " + value);
        }
    }

    /** {@return the fraction top/bottom, in lowest terms} */
    static ExactNumber of(final BigInteger top, final BigInteger bottom) {
        return ExactNumber.of(new BigDecimal(top)).divide(ExactNumber.of(new BigDecimal(bottom)));
    }

    /** {@return top/√square, exactly, for a square above 0} */
    static ExactNumber quotientByRoot(final ExactNumber top, final ExactNumber square) {
        final ExactNumber size = top.multiply(top).divide(square).sqrt().orElseThrow();
        return top.signum() < 0 ? size.negate() : size;
    }

    /**
     * Checks that a product of many numbers is not too long to work with.
     * @param count how many numbers are multiplied
     * @param bits the most bits one of them has
     * @throws ArithmeticException when the product can have more than about 100,000 digits
     */
    static void requireFewDigits(final long count, final int bits) {
        if (count > LARGEST_BITS / bits) {
            throw new ArithmeticException("The probability has too many digits to be worked out exactly");
        }
    }

    /**
     * Checks that a double is a number, which can be infinite.
     * @throws IllegalArgumentException when it is NaN (not a number)
     */
    static void requireNumber(final double value) {
        if (Double.isNaN(value)) {
            throw new IllegalArgumentException("A number is needed, not NaN");
        }
    }
}
