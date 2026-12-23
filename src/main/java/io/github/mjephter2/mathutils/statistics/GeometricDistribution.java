package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.math.BigInteger;

/**
 * The geometric distribution: how many independent trials it takes to get the first success, that one
 * included, when each succeeds with the same probability p. An example is how many rolls of a die it
 * takes to get a six, with p = 1/6. The count is at least 1.
 *
 * <p>Some books count only the failures before the first success, which is one less.
 *
 * <p>Probabilities are exact fractions. Their digits grow with the value, so a probability with more
 * than about 100,000 digits is not worked out.
 *
 * @param success the probability p that a trial succeeds, a fraction above 0 and at most 1
 * @since 2.0.0
 */
public record GeometricDistribution(ExactNumber success) implements DiscreteDistribution {

    /** The most bits the denominator of a probability can have; 100,000 digits have about 332,000. */
    private static final int LARGEST_BITS = 332_000;

    /**
     * Checks the probability.
     * @param success the probability that a trial succeeds
     * @throws IllegalArgumentException when the probability is null, not a fraction, 0 (no trial would
     *     ever succeed), or not from 0 to 1
     */
    public GeometricDistribution {
        Fractions.requireProbability(success);
        if (success.signum() == 0) {
            throw new IllegalArgumentException("A geometric distribution needs a probability above 0");
        }
    }

    /**
     * Makes the distribution from a probability given as a double, read the way a person would write
     * it, as {@link ExactNumber#of(double)} does, so 0.1 is 1/10.
     * @param success the probability that a trial succeeds, above 0 and at most 1
     * @throws IllegalArgumentException when the probability is not above 0 and at most 1
     */
    public GeometricDistribution(final double success) {
        this(ExactNumber.of(success));
    }

    /** {@return the probability 1 − p that a trial fails} */
    public ExactNumber failure() {
        return ExactNumber.ONE.subtract(this.success);
    }

    /**
     * {@return P(X = value) = (1 − p)^(value − 1) · p; 0 for a value below 1}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactNumber probability(final long value) {
        return probabilityBetween(value, value);
    }

    /**
     * {@return P(low ≤ X ≤ high) = (1 − p)^(low − 1) − (1 − p)^high, with 1 for a low below it; 0 when
     * low is above high}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactNumber probabilityBetween(final long low, final long high) {
        final long before = Math.max(low, 1) - 1;
        if (before >= high) {
            return ExactNumber.ZERO;
        }
        if (isCertain()) {
            return before == 0 ? ExactNumber.ONE : ExactNumber.ZERO;
        }
        // With 1 - p = c/d, c^b/d^b - c^h/d^h = c^b·(d^(h - b) - c^(h - b))/d^h
        requireFewDigits(high);
        final int more = (int) (high - before);
        final BigInteger top = failures().pow((int) before)
                .multiply(this.success.denominator().pow(more).subtract(failures().pow(more)));
        return Fractions.of(top, this.success.denominator().pow((int) high));
    }

    /**
     * {@return P(X ≤ value) = 1 − (1 − p)^value; 0 for a value below 1}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactNumber probabilityAtMost(final long value) {
        return probabilityBetween(1, value);
    }

    /**
     * {@return P(X ≥ value) = (1 − p)^(value − 1), the probability that the trials before it all fail; 1
     * for a value below 1}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactNumber probabilityAtLeast(final long value) {
        final long before = Math.max(value, 1) - 1;
        if (isCertain()) {
            return before == 0 ? ExactNumber.ONE : ExactNumber.ZERO;
        }
        requireFewDigits(before);
        return Fractions.of(failures().pow((int) before), this.success.denominator().pow((int) before));
    }

    /** {@return whether every trial succeeds} */
    private boolean isCertain() {
        return this.success.equals(ExactNumber.ONE);
    }

    /** {@return the top of the fraction 1 − p, over the same denominator as p} */
    private BigInteger failures() {
        return this.success.denominator().subtract(this.success.wholePart());
    }

    /** Checks that the denominator of p to a power is not too long to work with. */
    private void requireFewDigits(final long power) {
        if (power > LARGEST_BITS / this.success.denominator().bitLength()) {
            throw new ArithmeticException("The probability has too many digits to be worked out exactly");
        }
    }

    /** {@return the mean 1/p} */
    @Override
    public ExactNumber mean() {
        return ExactNumber.ONE.divide(this.success);
    }

    /** {@return the variance (1 − p)/p²} */
    @Override
    public ExactNumber variance() {
        return failure().divide(this.success.multiply(this.success));
    }
}
