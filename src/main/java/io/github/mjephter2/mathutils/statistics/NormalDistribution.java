package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;

/**
 * The normal distribution, the bell curve: a measurement that is spread evenly to both sides of its mean
 * μ and gets rarer with distance, as set by its standard deviation σ. Examples are heights, measuring
 * errors and averages of many values.
 *
 * <p>Its probabilities are areas that have no formula, so they come as doubles, which keep their digits
 * far from the mean and for narrow ranges. The exact methods give an answer only at the mean, where the
 * probability on each side is 1/2, and for an empty range. {@code double} arguments are read the way a
 * person would write them, as {@link ExactNumber#of(double)} does.
 *
 * @param mean the mean μ, a fraction
 * @param standardDeviation the standard deviation σ, above 0; it can have a square root, such as √2 for
 *     a variance of 2
 * @since 2.0.0
 */
public record NormalDistribution(ExactNumber mean, ExactNumber standardDeviation) implements ContinuousDistribution {

    private static final ExactNumber HALF = ExactNumber.fraction(1, 2);

    /**
     * Checks the mean and the standard deviation.
     * @param mean the mean
     * @param standardDeviation the standard deviation
     * @throws IllegalArgumentException when the mean is null or not a fraction, or the standard deviation
     *     is null or not above 0
     */
    public NormalDistribution {
        Fractions.requireFraction(mean);
        if (standardDeviation == null || standardDeviation.signum() <= 0) {
            throw new IllegalArgumentException("The standard deviation of a normal distribution is above 0, not "
                    + standardDeviation);
        }
    }

    /**
     * Makes the distribution from doubles, read the way a person would write them, so 0.1 is 1/10.
     * @param mean the mean
     * @param standardDeviation the standard deviation, above 0
     * @throws IllegalArgumentException when a number is not finite, or the standard deviation is not
     *     above 0
     */
    public NormalDistribution(final double mean, final double standardDeviation) {
        this(ExactNumber.of(mean), ExactNumber.of(standardDeviation));
    }

    /**
     * {@return the standard score of a value, also called its z-score: how many standard deviations it
     * lies above the mean, (value − μ)/σ, which is negative below the mean}
     * @param value the value, which can be infinite
     * @throws IllegalArgumentException when the value is NaN (not a number)
     */
    public double standardScore(final double value) {
        Fractions.requireNumber(value);
        return Double.isInfinite(value) ? value
                : ExactNumber.of(value).subtract(this.mean).divide(this.standardDeviation).doubleValue();
    }

    /** {@return the density at a value: e^(−z²/2)/(σ√(2π)), where z is the value's standard score} */
    @Override
    public double density(final double value) {
        return StandardNormal.density(standardScore(value)) / this.standardDeviation.doubleValue();
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtMost(final double value) {
        return StandardNormal.atLeast(-standardScore(value));
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityAtLeast(final double value) {
        return StandardNormal.atLeast(standardScore(value));
    }

    /** {@inheritDoc} */
    @Override
    public double probabilityBetween(final double low, final double high) {
        final double from = standardScore(low);
        final double to = standardScore(high);
        if (low >= high) {
            return 0;
        }
        if (Double.isInfinite(low)) {
            return probabilityAtMost(high);
        }
        if (Double.isInfinite(high)) {
            return probabilityAtLeast(low);
        }
        return StandardNormal.between(from, to, ExactNumber.of(high).subtract(ExactNumber.of(low))
                .divide(this.standardDeviation).doubleValue());
    }

    /** {@inheritDoc} For probabilities 0 and 1 it is infinite. */
    @Override
    public double quantile(final double probability) {
        if (!(probability >= 0 && probability <= 1)) {
            throw new IllegalArgumentException("A probability is a number from 0 to 1, not " + probability);
        }
        if (probability == 0) {
            return Double.NEGATIVE_INFINITY;
        }
        return probability == 1 ? Double.POSITIVE_INFINITY
                : this.mean.add(this.standardDeviation.multiply(ExactNumber.of(StandardNormal.quantile(probability))))
                        .doubleValue();
    }

    /** {@return 1/2 at the mean, and nothing elsewhere} */
    @Override
    public Optional<ExactValue> exactProbabilityAtMost(final ExactNumber value) {
        Fractions.requireFraction(value);
        return value.equals(this.mean) ? Optional.of(HALF) : Optional.empty();
    }

    /** {@return 1/2 at the mean, and nothing elsewhere} */
    @Override
    public Optional<ExactValue> exactProbabilityAtLeast(final ExactNumber value) {
        return exactProbabilityAtMost(value);
    }

    /** {@return 0 when low is not below high, and nothing otherwise} */
    @Override
    public Optional<ExactValue> exactProbabilityBetween(final ExactNumber low, final ExactNumber high) {
        Fractions.requireFraction(low);
        Fractions.requireFraction(high);
        return high.subtract(low).signum() <= 0 ? Optional.of(ExactNumber.ZERO) : Optional.empty();
    }

    /** {@return the mean for probability 1/2, and nothing for any other} */
    @Override
    public Optional<ExactValue> exactQuantile(final ExactNumber probability) {
        Fractions.requireProbability(probability);
        return probability.equals(HALF) ? Optional.of(this.mean) : Optional.empty();
    }

    /** {@return the variance σ²} */
    @Override
    public ExactNumber variance() {
        return this.standardDeviation.multiply(this.standardDeviation);
    }
}
