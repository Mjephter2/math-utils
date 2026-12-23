package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.Combinatorics;
import io.github.mjephter2.mathutils.core.ExactNumber;

import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * The binomial distribution: how many of n independent trials succeed, when each succeeds with the same
 * probability p. An example is how many sixes ten rolls of a die give, with n = 10 and p = 1/6.
 *
 * <p>Probabilities are exact fractions. Their digits grow with the number of trials, so this suits up
 * to some tens of thousands of trials.
 *
 * @param trials the number n of trials, at least 1
 * @param success the probability p that a trial succeeds, a fraction from 0 to 1
 * @since 2.0.0
 */
public record BinomialDistribution(int trials, ExactNumber success) implements DiscreteDistribution {

    /**
     * Checks both parts.
     * @param trials the number of trials
     * @param success the probability that a trial succeeds
     * @throws IllegalArgumentException when there are no trials, or the probability is null, not a
     *     fraction, or not from 0 to 1
     */
    public BinomialDistribution {
        if (trials < 1) {
            throw new IllegalArgumentException("A binomial distribution needs at least one trial, not " + trials);
        }
        if (success == null || !success.isRational() || success.signum() < 0
                || success.subtract(ExactNumber.ONE).signum() > 0) {
            throw new IllegalArgumentException("A probability is a fraction from 0 to 1, not " + success);
        }
    }

    /**
     * Makes the distribution from a probability given as a double, read the way a person would write
     * it, as {@link ExactNumber#of(double)} does, so 0.1 is 1/10.
     * @param trials the number of trials, at least 1
     * @param success the probability that a trial succeeds, from 0 to 1
     * @throws IllegalArgumentException when there are no trials or the probability is not from 0 to 1
     */
    public BinomialDistribution(final int trials, final double success) {
        this(trials, ExactNumber.of(success));
    }

    /** {@return the probability 1 − p that a trial fails} */
    public ExactNumber failure() {
        return ExactNumber.ONE.subtract(this.success);
    }

    /** {@return P(X = value) = C(n, value) · p^value · (1 − p)^(n − value); 0 for a value below 0 or above n} */
    @Override
    public ExactNumber probability(final long value) {
        return probabilityBetween(value, value);
    }

    /** {@inheritDoc} */
    @Override
    public ExactNumber probabilityBetween(final long low, final long high) {
        if (Math.max(low, 0) > Math.min(high, this.trials)) {
            return ExactNumber.ZERO;
        }
        final int first = (int) Math.max(low, 0);
        final int last = (int) Math.min(high, this.trials);
        final BigInteger wins = this.success.wholePart();
        final BigInteger losses = this.success.denominator().subtract(wins);
        if (losses.signum() == 0) {
            return last == this.trials ? ExactNumber.ONE : ExactNumber.ZERO;
        }
        // With p = a/d and 1 - p = b/d, every probability is a whole number C(n, k)·a^k·b^(n - k) over d^n,
        // and the next whole number is this one times (n - k)·a over (k + 1)·b
        BigInteger term = Combinatorics.binomial(this.trials, first).multiply(wins.pow(first))
                .multiply(losses.pow(this.trials - first));
        BigInteger sum = term;
        for (int k = first; k < last; k++) {
            term = term.multiply(wins.multiply(BigInteger.valueOf(this.trials - k)))
                    .divide(losses.multiply(BigInteger.valueOf(k + 1L)));
            sum = sum.add(term);
        }
        return whole(sum).divide(whole(this.success.denominator().pow(this.trials)));
    }

    private static ExactNumber whole(final BigInteger value) {
        return ExactNumber.of(new BigDecimal(value));
    }

    /** {@inheritDoc} */
    @Override
    public ExactNumber probabilityAtMost(final long value) {
        return probabilityBetween(0, value);
    }

    /** {@inheritDoc} */
    @Override
    public ExactNumber probabilityAtLeast(final long value) {
        return probabilityBetween(value, this.trials);
    }

    /** {@return the mean n · p} */
    @Override
    public ExactNumber mean() {
        return ExactNumber.of(this.trials).multiply(this.success);
    }

    /** {@return the variance n · p · (1 − p)} */
    @Override
    public ExactNumber variance() {
        return mean().multiply(failure());
    }
}
