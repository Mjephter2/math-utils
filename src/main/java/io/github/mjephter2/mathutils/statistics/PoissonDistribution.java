package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.Combinatorics;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.math.BigInteger;

/**
 * The Poisson distribution: how many times something happens in a stretch of time or space, when it
 * happens λ times on average and each time is independent of the others. An example is how many calls a
 * help desk gets in an hour, when it gets 4 an hour on average.
 *
 * <p>Probabilities are exact: a fraction times e<sup>−λ</sup>, such as 8e<sup>−4</sup>. Their digits grow
 * with the value, so a probability with more than about 100,000 digits is not worked out.
 *
 * @param rate the average λ, a fraction above 0
 * @since 2.0.0
 */
public record PoissonDistribution(ExactNumber rate) implements DiscreteDistribution {

    /**
     * Checks the average.
     * @param rate the average
     * @throws IllegalArgumentException when the average is null, not a fraction, or not above 0
     */
    public PoissonDistribution {
        if (rate == null || !rate.isRational() || rate.signum() <= 0) {
            throw new IllegalArgumentException("The average of a Poisson distribution is a fraction above 0, not "
                    + rate);
        }
    }

    /**
     * Makes the distribution from an average given as a double, read the way a person would write it,
     * as {@link ExactNumber#of(double)} does, so 0.1 is 1/10.
     * @param rate the average, above 0
     * @throws IllegalArgumentException when the average is not a finite number above 0
     */
    public PoissonDistribution(final double rate) {
        this(ExactNumber.of(rate));
    }

    /**
     * {@return P(X = value) = λ^value / value! · e^(−λ); 0 for a value below 0}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactValue probability(final long value) {
        return probabilityBetween(value, value);
    }

    /**
     * {@return P(low ≤ X ≤ high), the sum of λ^k / k! for k from low to high, times e^(−λ); 0 when low is
     * above high}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactValue probabilityBetween(final long low, final long high) {
        final long first = Math.max(low, 0);
        return first > high ? ExactNumber.ZERO : power().multiply(sum(first, high));
    }

    /**
     * {@return P(X ≤ value); 0 for a value below 0}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactValue probabilityAtMost(final long value) {
        return probabilityBetween(0, value);
    }

    /**
     * {@return P(X ≥ value) = 1 − P(X ≤ value − 1); 1 for a value of 0 or below}
     * @throws ArithmeticException when the probability has too many digits to work out
     */
    @Override
    public ExactValue probabilityAtLeast(final long value) {
        if (value <= 0) {
            return ExactNumber.ONE;
        }
        return ((ExactPower) power().multiply(sum(0, value - 1).negate())).add(ExactNumber.ONE);
    }

    /** {@return e^(−λ), which is never a fraction} */
    private ExactPower power() {
        return (ExactPower) ExactPower.exp(this.rate.negate());
    }

    /** {@return the sum of λ^k / k! for k from low to high} */
    private ExactNumber sum(final long low, final long high) {
        final BigInteger a = this.rate.wholePart();
        final BigInteger d = this.rate.denominator();
        Fractions.requireFewDigits(high, Math.max(a.bitLength(), d.bitLength()) + Long.SIZE
                - Long.numberOfLeadingZeros(high) + 1);
        // λ^low/low! · (1 + λ/(low + 1) · (1 + λ/(low + 2) · (...))), from the inside out as top/bottom
        BigInteger top = BigInteger.ONE;
        BigInteger bottom = BigInteger.ONE;
        for (long k = high; k > low; k--) {
            bottom = bottom.multiply(d.multiply(BigInteger.valueOf(k)));
            top = bottom.add(top.multiply(a));
        }
        return Fractions.of(top.multiply(a.pow((int) low)),
                bottom.multiply(d.pow((int) low)).multiply(Combinatorics.factorial(low)));
    }

    /** {@return the mean λ} */
    @Override
    public ExactNumber mean() {
        return this.rate;
    }

    /** {@return the variance, which is λ too} */
    @Override
    public ExactNumber variance() {
        return this.rate;
    }
}
