package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;

/**
 * The exponential distribution: how long you wait for something that happens λ times per unit of time on
 * average, when each time is independent of the others. An example is the wait for the next call at a
 * help desk that gets 4 calls an hour on average: 1/4 of an hour on average.
 *
 * <p>Probabilities are exact where one power of e is enough, such as 1 − e<sup>−2</sup>, and quantiles are
 * exact logarithms, such as ln(2)/4 for the median. {@code double} arguments are read the way a person
 * would write them, as {@link ExactNumber#of(double)} does.
 *
 * @param rate the average number of times λ per unit of time, a fraction above 0
 * @since 2.0.0
 */
public record ExponentialDistribution(ExactNumber rate) implements ContinuousDistribution {

    /**
     * Checks the rate.
     * @param rate the rate
     * @throws IllegalArgumentException when the rate is null, not a fraction, or not above 0
     */
    public ExponentialDistribution {
        if (rate == null || !rate.isRational() || rate.signum() <= 0) {
            throw new IllegalArgumentException("The rate of an exponential distribution is a fraction above 0, not "
                    + rate);
        }
    }

    /**
     * Makes the distribution from a rate given as a double, read the way a person would write it, so 0.1
     * is 1/10.
     * @param rate the rate, above 0
     * @throws IllegalArgumentException when the rate is not a finite number above 0
     */
    public ExponentialDistribution(final double rate) {
        this(ExactNumber.of(rate));
    }

    /** {@return the density at a value: λe^(−λ·value) from 0 on, and 0 below 0} */
    @Override
    public double density(final double value) {
        Fractions.requireNumber(value);
        return value < 0 ? 0 : this.rate.doubleValue() * probabilityAtLeast(value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtMost(final double value) {
        return probabilityBetween(0, value);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtLeast(final double value) {
        return probabilityBetween(value, Double.POSITIVE_INFINITY);
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityBetween(final double low, final double high) {
        Fractions.requireNumber(low);
        Fractions.requireNumber(high);
        final double first = Math.max(low, 0);
        if (first >= high) {
            return 0;
        }
        final ExactNumber start = ExactNumber.of(first);
        final double beyondStart = Math.exp(exponent(start).doubleValue());
        if (Double.isInfinite(high)) {
            return beyondStart;
        }
        // e^(−λ·low) · (1 − e^(−λ(high − low))) keeps its digits when the two ends are close together
        return beyondStart * -Math.expm1(exponent(ExactNumber.of(high).subtract(start)).doubleValue());
    }

    /** {@return the quantile −ln(1 − probability)/λ, which is infinite for probability 1} */
    @Override
    public double quantile(final double probability) {
        if (!(probability >= 0 && probability <= 1)) {
            throw new IllegalArgumentException("A probability is a number from 0 to 1, not " + probability);
        }
        return probability == 1 ? Double.POSITIVE_INFINITY
                : ExactNumber.of(-Math.log1p(-probability)).divide(this.rate).doubleValue();
    }

    /** {@return P(X ≤ value) = 1 − e^(−λ·value), or 0 for a value of 0 or below; never empty} */
    @Override
    public Optional<ExactValue> exactProbabilityAtMost(final ExactNumber value) {
        return Optional.of(beyond(value) instanceof ExactPower power
                ? ((ExactPower) power.multiply(ExactNumber.of(-1))).add(ExactNumber.ONE) : ExactNumber.ZERO);
    }

    /** {@return P(X ≥ value) = e^(−λ·value), or 1 for a value of 0 or below; never empty} */
    @Override
    public Optional<ExactValue> exactProbabilityAtLeast(final ExactNumber value) {
        return Optional.of(beyond(value));
    }

    /**
     * {@return P(low ≤ X ≤ high) = e^(−λ·low) − e^(−λ·high), 0 when low is above high; empty when both
     * ends are above 0 and differ, as two different powers of e cannot be held as one exact value}
     */
    @Override
    public Optional<ExactValue> exactProbabilityBetween(final ExactNumber low, final ExactNumber high) {
        Fractions.requireFraction(low);
        Fractions.requireFraction(high);
        if (high.subtract(low).signum() <= 0) {
            return Optional.of(ExactNumber.ZERO);
        }
        return low.signum() <= 0 ? exactProbabilityAtMost(high) : Optional.empty();
    }

    /** {@return −ln(1 − probability)/λ; empty for probability 1, as no value is large enough} */
    @Override
    public Optional<ExactValue> exactQuantile(final ExactNumber probability) {
        Fractions.requireProbability(probability);
        return ExactLogarithm.ln(ExactNumber.ONE.subtract(probability))
                .flatMap(log -> log.times(ExactNumber.of(-1).divide(this.rate)));
    }

    /** {@return the mean 1/λ} */
    @Override
    public ExactNumber mean() {
        return ExactNumber.ONE.divide(this.rate);
    }

    /** {@return the variance 1/λ²} */
    @Override
    public ExactNumber variance() {
        return mean().multiply(mean());
    }

    /** {@return −λ·value} */
    private ExactNumber exponent(final ExactNumber value) {
        return this.rate.multiply(value).negate();
    }

    /** {@return P(X ≥ value): a power of e for a value above 0, and the number 1 for any other} */
    private ExactValue beyond(final ExactNumber value) {
        Fractions.requireFraction(value);
        return value.signum() <= 0 ? ExactNumber.ONE : ExactPower.exp(exponent(value));
    }
}
